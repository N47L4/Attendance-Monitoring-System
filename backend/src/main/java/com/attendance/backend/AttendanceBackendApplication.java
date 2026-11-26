package com.attendance.backend;

import java.util.Arrays;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AttendanceBackendApplication {

	public static void main(String[] args) {
		SpringApplication application = new SpringApplication(AttendanceBackendApplication.class);
		if (Arrays.asList(args).contains("--bootstrap-master-admin")) {
			application.setWebApplicationType(WebApplicationType.NONE);
		}
		application.run(args);
	}

}
