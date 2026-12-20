package com.example.sd_24_striker_be;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ComponentScan(basePackages = "com.example.sd_24_striker_be")
@EnableScheduling
public class
Sd24StrikerBeApplication {

    public static void main(String[] args) {
        SpringApplication.run(Sd24StrikerBeApplication.class, args);
    }

}
