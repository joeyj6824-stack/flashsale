package com.flashsale.auth.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "com.flashsale.auth.infrastructure.adapter.out.persistence")
public class JpaConfig {
}
