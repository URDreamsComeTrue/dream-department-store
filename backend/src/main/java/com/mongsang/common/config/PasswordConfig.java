package com.mongsang.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 비밀번호 해시. BCrypt는 일부러 느리게(약 0.1초) 계산하고, 같은 비밀번호도 매번 다른 소금(salt)을 넣어 다른 해시가 나온다. 그래서
 * DB가 새어도 원래 비밀번호를 거꾸로 알아내기 어렵다.
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
