package com.splitwise;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// @SpringBootApplication tells Spring to start a web server and to
// look for controllers in this package and its sub-packages.
@SpringBootApplication
public class SplitwiseApplication {
    public static void main(String[] args) {
        SpringApplication.run(SplitwiseApplication.class, args);
    }
}
