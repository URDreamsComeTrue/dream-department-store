package com.mongsang.member.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 인증 메일 설정. application.yml의 mongsang.mail.* 값이 들어온다. SMTP 주소와 계정은 Spring 기본 설정(spring.mail.*)을 쓴다.
 *
 * @param from 보내는 사람 주소
 * @param logCode true면 SMTP 설정이 없을 때 메일 대신 로그에 인증번호를 남긴다. 로컬 개발 전용이며 운영에서는 켜지 않는다
 */
@ConfigurationProperties(prefix = "mongsang.mail")
public record VerificationMailProperties(String from, boolean logCode) {}
