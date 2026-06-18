package com.flashsale.flashsale.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "com.flashsale.flashsale.infrastructure.adapter.out.persistence")
public class JpaConfig {
}
