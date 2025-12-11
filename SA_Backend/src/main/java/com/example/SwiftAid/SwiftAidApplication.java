package com.example.SwiftAid;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(basePackages = {"com.example.SwiftAid", "com.swiftaid"})
@EnableJpaRepositories(basePackages = {"com.swiftaid.repository", "com.swiftaid.contact", "com.swiftaid.emergency", "com.swiftaid.admin", "com.swiftaid.payment", "com.swiftaid.review"})
@EntityScan(basePackages = {"com.swiftaid.model", "com.swiftaid.contact", "com.swiftaid.emergency", "com.swiftaid.admin", "com.swiftaid.payment", "com.swiftaid.review"})
public class SwiftAidApplication {

	public static void main(String[] args) {
		SpringApplication.run(SwiftAidApplication.class, args);
	}

}
