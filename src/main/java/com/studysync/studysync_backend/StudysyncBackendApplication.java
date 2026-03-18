package com.studysync.studysync_backend;

import com.studysync.config.JwtConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.studysync")
@EntityScan(basePackages = "com.studysync.entity")
@EnableJpaRepositories(basePackages = "com.studysync.repository")
@EnableConfigurationProperties(JwtConfig.class)
public class StudysyncBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(StudysyncBackendApplication.class, args);
	}

}
