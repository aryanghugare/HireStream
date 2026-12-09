package com.aryan.hirestream.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;

/** Application service: candidates apply to jobs, employers review them (own database, hirestream_application). */
@SpringBootApplication
@EnableFeignClients
@EnableAsync
public class ApplicationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApplicationServiceApplication.class, args);
    }
}
