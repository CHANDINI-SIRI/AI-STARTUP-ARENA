package com.grid07.arena;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AiStartupArenaApplication {

	public static void main(String[] args) {
		SpringApplication.run(AiStartupArenaApplication.class, args);
	}

}
