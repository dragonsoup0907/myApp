package com.inzent.taskhistory.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

// 서비스와 공통 빈. 트랜잭션 설정(JpaConfig)과 같은 루트 컨텍스트에 둔다
@Configuration
@ComponentScan(basePackages = "com.inzent.taskhistory.service")
public class RootConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}