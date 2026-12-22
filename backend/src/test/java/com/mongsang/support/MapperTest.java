package com.mongsang.support;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;

/**
 * Mapper(SQL) 테스트용 애너테이션.
 *
 * <p>MyBatis 관련 Bean만 띄우고, 진짜 MySQL(Testcontainers)에 연결한다. 테스트마다 트랜잭션을 롤백하므로 데이터가 남지
 * 않는다.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportTestcontainers(MysqlTestContainer.class)
public @interface MapperTest {}
