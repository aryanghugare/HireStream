package com.aryan.hirestream.common.config;

import com.aryan.hirestream.common.exception.GlobalExceptionHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Services scan only their own package (e.g. com.aryan.hirestream.user), so they would
 * not find beans in common-lib. Listing this class in
 * META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
 * makes Spring Boot load it automatically in any service that depends on common-lib.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(GlobalExceptionHandler.class)
public class CommonWebAutoConfiguration {

    /**
     * One clock for every service, in the business time zone. A job's application deadline is a
     * calendar date, so "has it passed?" must be judged in the users' time zone, not in whatever
     * zone the server happens to run in (a UTC server would be 5.5 hours off for India).
     * A bean (not Clock.system... inline) so tests can fix "now".
     */
    @Bean
    @ConditionalOnMissingBean
    public Clock clock(@Value("${hirestream.time-zone:Asia/Kolkata}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }
}
