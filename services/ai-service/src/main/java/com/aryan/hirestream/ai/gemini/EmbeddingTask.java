package com.aryan.hirestream.ai.gemini;

/**
 * Gemini embeds a text slightly differently depending on its role: stored documents (jobs)
 * versus the query used to search them (a resume, or a job when looking for similar jobs).
 */
public enum EmbeddingTask {
    RETRIEVAL_DOCUMENT,
    RETRIEVAL_QUERY
}
