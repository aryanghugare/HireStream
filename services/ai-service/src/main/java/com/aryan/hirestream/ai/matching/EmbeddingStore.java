package com.aryan.hirestream.ai.matching;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * pgvector access with plain SQL. Vectors are sent as text ('[0.1,0.2,...]') and cast with ::vector.
 * Similarity = 1 - cosine distance (the <=> operator), so 1.0 = same direction.
 */
@Repository
@RequiredArgsConstructor
public class EmbeddingStore {

    /** One nearest-neighbour result. */
    public record Hit(long jobId, double similarity) {
    }

    private final JdbcTemplate jdbc;

    public Map<Long, String> jobHashes() {
        Map<Long, String> hashes = new HashMap<>();
        jdbc.query("SELECT job_id, content_hash FROM job_embedding", rs -> {
            hashes.put(rs.getLong(1), rs.getString(2));
        });
        return hashes;
    }

    public void upsertJob(long jobId, String hash, float[] vector) {
        jdbc.update("""
                INSERT INTO job_embedding (job_id, content_hash, embedding, indexed_at) VALUES (?, ?, ?::vector, now())
                ON CONFLICT (job_id) DO UPDATE SET content_hash = EXCLUDED.content_hash,
                    embedding = EXCLUDED.embedding, indexed_at = now()
                """, jobId, hash, literal(vector));
    }

    /** Removes jobs that are no longer visible (closed, expired, company suspended, deleted). */
    public int deleteJobsNotIn(Collection<Long> keep) {
        if (keep.isEmpty()) {
            return jdbc.update("DELETE FROM job_embedding");
        }
        return jdbc.update("DELETE FROM job_embedding WHERE NOT (job_id = ANY (?::bigint[]))", arrayLiteral(keep));
    }

    public int countJobs() {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM job_embedding", Integer.class);
        return n == null ? 0 : n;
    }

    public Optional<float[]> jobVector(long jobId) {
        return jdbc.query("SELECT embedding::text FROM job_embedding WHERE job_id = ?",
                (rs, i) -> parse(rs.getString(1)), jobId).stream().findFirst();
    }

    /** The closest jobs to a vector, best first; excludeJobId leaves one job out (the job itself). */
    public List<Hit> nearestJobs(float[] query, int limit, Long excludeJobId) {
        return jdbc.query("""
                SELECT job_id, 1 - (embedding <=> ?::vector) AS similarity
                FROM job_embedding
                WHERE job_id <> ?
                ORDER BY embedding <=> ?::vector
                LIMIT ?
                """, (rs, i) -> new Hit(rs.getLong(1), rs.getDouble(2)),
                literal(query), excludeJobId == null ? -1L : excludeJobId, literal(query), limit);
    }

    /** A cached resume vector, if the resume text has not changed since it was embedded. */
    public Optional<float[]> resumeVector(long resumeId, String hash) {
        return jdbc.query("SELECT embedding::text FROM resume_embedding WHERE resume_id = ? AND content_hash = ?",
                (rs, i) -> parse(rs.getString(1)), resumeId, hash).stream().findFirst();
    }

    public void upsertResume(long resumeId, String hash, float[] vector) {
        jdbc.update("""
                INSERT INTO resume_embedding (resume_id, content_hash, embedding, indexed_at) VALUES (?, ?, ?::vector, now())
                ON CONFLICT (resume_id) DO UPDATE SET content_hash = EXCLUDED.content_hash,
                    embedding = EXCLUDED.embedding, indexed_at = now()
                """, resumeId, hash, literal(vector));
    }

    static String literal(float[] v) {
        StringBuilder sb = new StringBuilder(v.length * 10).append('[');
        for (int i = 0; i < v.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(v[i]);
        }
        return sb.append(']').toString();
    }

    static float[] parse(String text) {
        String body = text.substring(1, text.length() - 1);
        if (body.isBlank()) return new float[0];
        String[] parts = body.split(",");
        float[] v = new float[parts.length];
        for (int i = 0; i < parts.length; i++) v[i] = Float.parseFloat(parts[i]);
        return v;
    }

    private static String arrayLiteral(Collection<Long> ids) {
        return "{" + String.join(",", ids.stream().map(String::valueOf).toList()) + "}";
    }
}
