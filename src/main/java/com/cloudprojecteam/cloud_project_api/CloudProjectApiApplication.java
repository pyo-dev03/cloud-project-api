package com.cloudprojecteam.cloud_project_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@ConfigurationPropertiesScan
@SpringBootApplication
public class CloudProjectApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(CloudProjectApiApplication.class, args);
	}

}
