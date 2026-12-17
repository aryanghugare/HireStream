# HireStream benchmarks

Measured on 17 Dec 2026 with `scripts/benchmark/bench.py` (Python standard library only, so anyone can re-run it).

## Setup
- **Machine:** Apple M2 MacBook (8 cores, 8 GB RAM), Docker Desktop with 8 CPUs / 8 GB.
- **Stack:** the full Docker setup (`docker/docker-compose.app.yml`): 22 containers, 512 MB limit per Java service. Requests go through nginx → gateway → service, the same path users take.
- **Data:** 127 open jobs (120 created with `bench.py seed`), 12 applications, one candidate with a default résumé.
- **Load:** 400 requests per endpoint (100 for the AI endpoint), 16 at a time, signed in as a job seeker. The gateway rate limit was turned off (`RATE_LIMIT_ENABLED=false`), since 400 requests a minute from one user would rightly be throttled.
- **Warm-up:** numbers are from the second run. In the first run after startup, job search had a p95 of about 1.4 s while the JVMs were still compiling hot code.

## API latency (warm)

| Endpoint | p50 | p95 | p99 | Requests/s |
|---|---|---|---|---|
| Job search, page of 20 | 43 ms | 199 ms | 246 ms | 256 |
| Job search, keyword "java" | 50 ms | 106 ms | 134 ms | 288 |
| Job details | 24 ms | 39 ms | 43 ms | 617 |
| Skills list (Redis cache) | 12 ms | 38 ms | 45 ms | 1,031 |
| Saved jobs | 24 ms | 230 ms | 313 ms | 298 |
| My applications | 29 ms | 62 ms | 79 ms | 488 |
| AI job matching (pgvector, cached résumé vector) | 213 ms | 390 ms | 463 ms | 70 |

0 errors across all 2,500 requests. AI-matching p95 rose to about 1.4 s in a run that overlapped the scheduled job indexer (it was embedding 20 new jobs at the same time).

## AI (Google Gemini)

Token counts come from Gemini's own usage figures, logged per call by ai-service (`gemini op=... inputTokens=... outputTokens=...`). Prices are Google's published paid-tier rates as of Dec 2026: gemini-3.5-flash at $1.50 / $9.00 per 1M input / output tokens, gemini-embedding-001 at $0.15 per 1M tokens. They are arguments to the script (`--input-price`, `--output-price`, `--embed-price`) because they change.

| Operation | Tokens per call | Cost per call | Per $1 |
|---|---|---|---|
| Application screening (gemini-3.5-flash) | ~560 in, ~225 out | ~$0.0029 (about ₹0.25) | ~350 screenings |
| Embedding a job or résumé (gemini-embedding-001) | ~250 (estimate) | ~$0.00004 | ~27,000 texts |

Indexing all 127 jobs cost about half a US cent; the indexer only re-embeds jobs whose text changed.

**Latency:** on 17 Dec, the free-tier key was heavily throttled: a screening took 51–57 s, and many calls got HTTP 429 or timed out. These are Google-side numbers for the free tier, not the app's. The app handles this as designed: screening runs in the background after the application is saved (applying never waits for the AI), failed screenings are retried by a scheduled job, and users see "not screened yet" instead of an error. An embedding batch of 20–50 texts took 1.6–2.1 s.

**Found and fixed while measuring:** application-service waited only 40 s for ai-service, while ai-service waits up to 60 s for Gemini. A slow screening that succeeded was paid for and then thrown away. application-service now waits 70 s.

## Re-run
```bash
# full stack, rate limit off for the load test
RATE_LIMIT_ENABLED=false docker compose -f docker/docker-compose.yml -f docker/docker-compose.app.yml --env-file docker/.env up -d --build
python3 scripts/benchmark/bench.py seed --employer <employer email> --candidate <candidate email> --jobs 120 --apply 12
python3 scripts/benchmark/bench.py http --candidate <candidate email> --requests 400 --concurrency 16
docker logs hirestream-ai-service 2>&1 | python3 scripts/benchmark/bench.py ai-cost
```
The employer's company must be verified (ACTIVE), and the candidate needs a default résumé. Remember to turn the rate limit back on.
