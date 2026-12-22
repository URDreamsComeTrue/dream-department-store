package com.mongsang.support;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;

/**
 * 전체 애플리케이션을 띄우는 통합 테스트용 애너테이션. 동시성 테스트처럼 실제 트랜잭션 커밋이 필요할 때 쓴다.
 *
 * <p>롤백되지 않으므로 테스트 시작 전에 DatabaseCleaner로 테이블을 비운다.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = "mongsang.auction.auto-close=false")
@ImportTestcontainers(MysqlTestContainer.class)
public @interface IntegrationTest {}
