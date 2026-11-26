package com.inzent.taskhistory.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

// 웹과 상관없는 공통 설정
@Configuration
@ComponentScan(basePackages = "com.inzent.taskhistory.service") // 적용 대상
public class RootConfig {
    // 비밀번호 BCrypt 단방향 해시 암호화기 등록
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}