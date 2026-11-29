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
    // 단방향이라 DB가 새어도 원래 비밀번호를 되돌릴 수 없고, 같은 비밀번호도 매번 다른 값으로 저장된다(솔트)
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}