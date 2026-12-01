package com.aryan.hirestream.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Central configuration server.
 * On startup each service asks this server for its config, e.g. GET /user-service/default
 * returns config-repo/application.yml (shared) + config-repo/user-service.yml (specific).
 */
@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}
