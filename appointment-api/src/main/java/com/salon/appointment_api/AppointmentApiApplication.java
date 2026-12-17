package com.salon.appointment_api;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AppointmentApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(AppointmentApiApplication.class, args);
	}

	/**
	 * "Now" for the slot engine and booking rules (BR5, BR6, BR10). Tests replace it with a fixed
	 * clock ({@code @Primary}) so time-dependent rules are deterministic.
	 */
	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

}
