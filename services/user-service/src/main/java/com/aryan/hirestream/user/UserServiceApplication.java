package com.aryan.hirestream.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * User service: owns the users table (its own database, hirestream_user),
 * handles signup/login and issues the JWTs the gateway verifies.
 */
@SpringBootApplication
public class UserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
