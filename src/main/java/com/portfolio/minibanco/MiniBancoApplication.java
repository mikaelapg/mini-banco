package com.portfolio.minibanco;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // liga o @Scheduled usado pelo OutboxPublisher
public class MiniBancoApplication {

    public static void main(String[] args) {
        SpringApplication.run(MiniBancoApplication.class, args);
    }
}
