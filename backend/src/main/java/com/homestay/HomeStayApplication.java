package com.homestay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HomeStayApplication {

    public static void main(String[] args) {
        SpringApplication.run(HomeStayApplication.class, args);
    }
}
