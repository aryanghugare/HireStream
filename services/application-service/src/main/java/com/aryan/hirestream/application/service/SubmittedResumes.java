package com.aryan.hirestream.application.service;

import com.aryan.hirestream.application.client.RemoteLookups;
import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.common.dto.ResumeResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * The resume exactly as it was when the candidate applied. A copy is stored with the application,
 * so the employer and the AI screening judge what was submitted: later edits to the resume, or
 * deleting it, do not change an application that was already sent.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SubmittedResumes {

    private final JsonMapper jsonMapper;
    private final RemoteLookups remote;

    /** The copy to store on the application at apply time. */
    public String snapshot(ResumeResponse resume) {
        return jsonMapper.writeValueAsString(resume);
    }

    /** The stored copy; applications from before copies were kept fall back to the live resume. */
    public ResumeResponse of(Application a) {
        if (a.getResumeSnapshot() != null) {
            try {
                return jsonMapper.readValue(a.getResumeSnapshot(), ResumeResponse.class);
            } catch (JacksonException e) {
                log.warn("Unreadable resume copy on application {}, using the live resume: {}", a.getId(), e.getMessage());
            }
        }
        return remote.submittedResume(a.getCandidateId(), a.getResumeId());
    }
}
