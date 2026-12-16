package com.aryan.hirestream.ai;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ai-service once failed to start with "No bean found of type feign.codec.Encoder": with Spring
 * Data's Pageable on the classpath, OpenFeign switches to an encoder this service cannot build.
 * Any new dependency that drags spring-data-commons in (e.g. a Spring Data starter) breaks startup,
 * so this test fails the build first.
 */
class ClasspathGuardTest {

    @Test
    void springDataCommons_isNotOnTheClasspath() {
        assertThatThrownBy(() -> Class.forName("org.springframework.data.domain.Pageable"))
                .isInstanceOf(ClassNotFoundException.class);
    }
}
