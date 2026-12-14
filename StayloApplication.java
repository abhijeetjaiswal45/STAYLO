package com.staylo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Entry point for the Staylo backend application.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableCaching
public class StayloApplication {

    public static void main(String[] args) {
        SpringApplication.run(StayloApplication.class, args);
    }
}
