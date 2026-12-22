package com.mongsang.support;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.mysql.MySQLContainer;

/**
 * 테스트용 MySQL 컨테이너. 모든 테스트가 static 필드 하나를 같이 쓰므로 컨테이너는 한 번만 뜬다.
 *
 * <p>@ServiceConnection이 컨테이너의 접속 주소를 spring.datasource에 자동으로 넣어 준다. 테스트가 끝나면
 * Testcontainers가 컨테이너를 정리한다.
 */
public interface MysqlTestContainer {

    @Container
    @ServiceConnection
    MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");
}
