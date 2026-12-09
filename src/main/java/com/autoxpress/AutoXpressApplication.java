package com.autoxpress;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// @SpringBootApplication combines three annotations:
//   @Configuration       - this class can define Spring beans
//   @EnableAutoConfiguration - Spring configures Tomcat, JPA, Jackson, etc. automatically
//   @ComponentScan       - finds our @Entity, @Service, @RestController classes
//                          inside com.autoxpress and its sub-packages
@SpringBootApplication
public class AutoXpressApplication {

    public static void main(String[] args) {
        // Starts the embedded server and creates all Spring-managed objects
        SpringApplication.run(AutoXpressApplication.class, args);
    }
}