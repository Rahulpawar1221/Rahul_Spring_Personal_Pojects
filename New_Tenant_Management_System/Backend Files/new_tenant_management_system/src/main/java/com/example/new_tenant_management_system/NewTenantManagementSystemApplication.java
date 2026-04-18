package com.example.new_tenant_management_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NewTenantManagementSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(NewTenantManagementSystemApplication.class, args);
		System.out.println("Application Started ....");
	}
}
