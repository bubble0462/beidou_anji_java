package com.reiatsushi.beidou;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class BeidouApplication {

    public static void main(String[] args) {
        SpringApplication.run(BeidouApplication.class, args);
    }

}
