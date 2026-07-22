package com.workpulse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class WorkPulseApplication {

	public static void main(String[] args) {
		SpringApplication.run(WorkPulseApplication.class, args);
	}

}