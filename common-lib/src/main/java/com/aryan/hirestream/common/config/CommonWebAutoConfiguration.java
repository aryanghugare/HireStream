package com.aryan.hirestream.common.config;

import com.aryan.hirestream.common.exception.GlobalExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Import;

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
}
