#!/usr/bin/env python3
"""HireStream benchmark: seed data, measure API latency, work out AI latency and cost.

Python 3.10+ standard library only. Run against a stack started with
docker/docker-compose.app.yml (or the services started by hand), e.g.

  # 1. realistic data through the public API: N jobs (+ K applications -> K AI screenings)
  python3 scripts/benchmark/bench.py --base http://localhost seed --employer emp@example.com --candidate cand@example.com --jobs 120 --apply 12
  # 2. HTTP latency under concurrent load (turn the gateway rate limit off first: RATE_LIMIT_ENABLED=false)
  python3 scripts/benchmark/bench.py http --candidate cand@example.com --requests 400 --concurrency 16
  # 3. AI latency + cost from ai-service's "gemini op=..." log lines
  docker logs hirestream-ai-service 2>&1 | python3 scripts/benchmark/bench.py ai-cost

Passwords come from --password (default password123) or the BENCH_PASSWORD environment variable.
"""
import argparse
import json
import os
import random
import re
import statistics
import sys
import time
import urllib.error
import urllib.request
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import date, timedelta


# ---------------------------------------------------------------- HTTP helpers

def call(base, method, path, token=None, body=None, timeout=90):
    req = urllib.request.Request(base + path, method=method)
    if token:
        req.add_header("Authorization", "Bearer " + token)
    data = None
    if body is not None:
        data = json.dumps(body).encode()
        req.add_header("Content-Type", "application/json")
    started = time.perf_counter()
    try:
        with urllib.request.urlopen(req, data, timeout=timeout) as r:
            raw, status = r.read(), r.status
    except urllib.error.HTTPError as e:
        raw, status = e.read(), e.code
    elapsed_ms = (time.perf_counter() - started) * 1000
    try:
        payload = json.loads(raw) if raw else None
    except ValueError:
        payload = None
    return status, payload, elapsed_ms


def login(base, email, password):
    status, payload, _ = call(base, "POST", "/auth/login", body={"email": email, "password": password})
    if status != 200:
        sys.exit(f"login failed for {email}: HTTP {status} {payload}")
    return payload["data"]["token"]


def percentile(values, p):
    """Nearest-rank percentile (p in 0..100)."""
    ordered = sorted(values)
    k = max(0, min(len(ordered) - 1, round(p / 100 * len(ordered) + 0.5) - 1))
    return ordered[k]


# ---------------------------------------------------------------- seed

TITLES = [
    ("Java Backend Developer", ["Java", "Spring Boot", "PostgreSQL"]),
    ("Senior Spring Boot Engineer", ["Java", "Spring Boot", "Kafka", "Docker"]),
    ("Full Stack Developer (React + Java)", ["Java", "React", "TypeScript"]),
    ("Frontend Engineer", ["React", "TypeScript"]),
    ("Data Engineer", ["Python", "Kafka", "PostgreSQL"]),
    ("Python Developer", ["Python", "Docker"]),
    ("DevOps Engineer", ["Docker", "Kubernetes", "AWS"]),
    ("Machine Learning Engineer", ["Python", "PyTorch"]),
    ("Android Developer", ["Kotlin"]),
    ("QA Automation Engineer", ["Java", "Selenium"]),
    ("Platform Engineer (Kafka)", ["Kafka", "Java", "Kubernetes"]),
    ("Cloud Engineer", ["AWS", "Docker"]),
]
CITIES = ["Pune", "Bengaluru", "Hyderabad", "Mumbai", "Chennai", "Delhi"]
MODES = ["REMOTE", "HYBRID", "ON_SITE"]
LEVELS = ["JUNIOR", "MID_LEVEL", "SENIOR_LEVEL"]


def seed(args):
    rnd = random.Random(42)
    emp = login(args.base, args.employer, args.password)
    _, cats, _ = call(args.base, "GET", "/api/job-categories", emp)
    _, skills, _ = call(args.base, "GET", "/api/job-skills", emp)
    category_id = cats["data"][0]["id"]
    skill_ids = {s["name"].lower(): s["id"] for s in skills["data"]}

    created = []
    for i in range(args.jobs):
        title, wanted = TITLES[i % len(TITLES)]
        level = LEVELS[i % len(LEVELS)]
        low = rnd.choice([6, 8, 10, 12, 15, 18]) * 100_000
        body = {
            "title": f"{title} #{i + 1}",
            "description": f"{title} working on {', '.join(wanted)}. Benchmark data created by scripts/benchmark/bench.py.",
            "requirements": f"Experience with {', '.join(wanted)}.",
            "responsibilities": "Design, build and run production services with the team.",
            "categoryId": category_id,
            "skillIds": [skill_ids[s.lower()] for s in wanted if s.lower() in skill_ids],
            "city": rnd.choice(CITIES), "country": "India",
            "workMode": rnd.choice(MODES), "jobType": "FULL_TIME", "experienceLevel": level,
            "minSalary": low, "maxSalary": low + 600_000, "currency": "INR", "openings": rnd.randint(1, 3),
            "applicationDeadline": (date.today() + timedelta(days=60)).isoformat(),
        }
        status, payload, _ = call(args.base, "POST", "/api/jobs", emp, body)
        if status not in (200, 201):
            sys.exit(f"create job failed: HTTP {status} {payload}")
        job_id = payload["data"]["id"]
        status, payload, _ = call(args.base, "PATCH", f"/api/jobs/{job_id}/publish", emp)
        if status != 200:
            sys.exit(f"publish job {job_id} failed: HTTP {status} {payload}")
        created.append(job_id)
    print(f"created and published {len(created)} jobs")

    if args.apply:
        cand = login(args.base, args.candidate, args.password)
        applied = 0
        for job_id in created[: args.apply]:
            status, payload, _ = call(args.base, "POST", "/api/applications", cand,
                                      {"jobId": job_id, "coverLetter": "I would like to apply."})
            applied += status in (200, 201)
        print(f"applied to {applied} jobs (each starts one AI screening in the background)")


# ---------------------------------------------------------------- http

def http(args):
    token = login(args.base, args.candidate, args.password)
    _, page, _ = call(args.base, "GET", "/api/jobs?size=50", token)
    job_ids = [j["id"] for j in page["data"]["content"]]
    if not job_ids:
        sys.exit("no open jobs: run the seed command first")
    print(f"{page['data']['totalElements']} open jobs; {args.requests} requests per endpoint, "
          f"{args.concurrency} at a time\n")

    endpoints = {
        "GET /api/jobs (search, page of 20)": lambda i: "/api/jobs?size=20&page=" + str(i % 3),
        "GET /api/jobs?keyword=java": lambda i: "/api/jobs?keyword=java&size=20",
        "GET /api/jobs/{id}": lambda i: f"/api/jobs/{job_ids[i % len(job_ids)]}",
        "GET /api/job-skills (Redis cache)": lambda i: "/api/job-skills",
        "GET /api/preferences/saved-jobs": lambda i: "/api/preferences/saved-jobs",
        "GET /api/applications/my": lambda i: "/api/applications/my",
        "GET /api/ai/match/jobs (pgvector)": lambda i: "/api/ai/match/jobs?limit=10",
    }
    print(f"{'endpoint':40} {'p50':>7} {'p95':>7} {'p99':>7} {'max':>7} {'req/s':>7} {'errors':>6}")
    results = {}
    for name, path_for in endpoints.items():
        call(args.base, "GET", path_for(0), token)                    # warm-up
        n = args.requests if "pgvector" not in name else min(args.requests, args.ai_requests)
        started = time.perf_counter()
        with ThreadPoolExecutor(args.concurrency) as pool:
            outcomes = list(pool.map(lambda i: call(args.base, "GET", path_for(i), token), range(n)))
        wall = time.perf_counter() - started
        times = [ms for status, _, ms in outcomes]
        errors = sum(1 for status, _, _ in outcomes if status >= 400)
        row = {"p50": percentile(times, 50), "p95": percentile(times, 95), "p99": percentile(times, 99),
               "max": max(times), "rps": n / wall, "errors": errors, "requests": n}
        results[name] = row
        print(f"{name:40} {row['p50']:6.0f}ms {row['p95']:6.0f}ms {row['p99']:6.0f}ms {row['max']:6.0f}ms "
              f"{row['rps']:7.1f} {errors:6d}")
    if args.json:
        with open(args.json, "w") as f:
            json.dump(results, f, indent=2)


# ---------------------------------------------------------------- ai-cost

LINE = re.compile(r"gemini op=(?P<op>\S+) model=(?P<model>\S+) latencyMs=(?P<ms>\d+)"
                  r"(?: inputTokens=(?P<inp>\d+) outputTokens=(?P<out>\d+))?(?: texts=(?P<texts>\d+))?")


def ai_cost(args):
    calls = defaultdict(list)
    for line in sys.stdin:
        m = LINE.search(line)
        if m:
            calls[m["op"]].append(m)
    if not calls:
        sys.exit("no 'gemini op=' lines found on stdin")
    print(f"prices: ${args.input_price}/1M input, ${args.output_price}/1M output tokens "
          f"(embeddings ${args.embed_price}/1M input, counted as ~{args.embed_tokens} tokens per text)\n")
    print(f"{'operation':24} {'calls':>5} {'p50':>7} {'p95':>7} {'in tok':>7} {'out tok':>7} {'$ per call':>11} {'calls per $1':>12}")
    for op, ms in sorted(calls.items()):
        lat = [int(m["ms"]) for m in ms]
        if ms[0]["texts"] is not None:      # embedding batch: no token counts in the response
            texts = statistics.mean(int(m["texts"]) for m in ms)
            inp, out = texts * args.embed_tokens, 0
            cost = inp * args.embed_price / 1e6
        else:
            inp = statistics.mean(int(m["inp"]) for m in ms)
            out = statistics.mean(int(m["out"]) for m in ms)
            cost = (inp * args.input_price + out * args.output_price) / 1e6
        print(f"{op:24} {len(ms):5d} {percentile(lat, 50):6d}ms {percentile(lat, 95):6d}ms {inp:7.0f} {out:7.0f} "
              f"{cost:11.5f} {1 / cost if cost else 0:12,.0f}")


# ---------------------------------------------------------------- main

def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--base", default=os.environ.get("BENCH_URL", "http://localhost"), help="frontend/gateway URL")
    p.add_argument("--password", default=os.environ.get("BENCH_PASSWORD", "password123"))
    sub = p.add_subparsers(dest="cmd", required=True)

    s = sub.add_parser("seed")
    s.add_argument("--employer", required=True, help="employer whose company is ACTIVE")
    s.add_argument("--candidate", help="job seeker with a default résumé (for --apply)")
    s.add_argument("--jobs", type=int, default=120)
    s.add_argument("--apply", type=int, default=0)

    h = sub.add_parser("http")
    h.add_argument("--candidate", required=True)
    h.add_argument("--requests", type=int, default=400)
    h.add_argument("--ai-requests", type=int, default=100, help="cap for the pgvector endpoint")
    h.add_argument("--concurrency", type=int, default=16)
    h.add_argument("--json", help="also write the results to this file")

    a = sub.add_parser("ai-cost")
    a.add_argument("--input-price", type=float, default=1.50, help="USD per 1M input tokens (gemini-3.5-flash)")
    a.add_argument("--output-price", type=float, default=9.00, help="USD per 1M output tokens (gemini-3.5-flash)")
    a.add_argument("--embed-price", type=float, default=0.15, help="USD per 1M tokens (gemini-embedding-001)")
    a.add_argument("--embed-tokens", type=int, default=250, help="assumed tokens per embedded job/résumé text")

    args = p.parse_args()
    {"seed": seed, "http": http, "ai-cost": ai_cost}[args.cmd](args)


if __name__ == "__main__":
    main()
