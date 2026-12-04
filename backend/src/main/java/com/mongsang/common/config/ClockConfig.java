package com.mongsang.common.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 현재 시각을 Bean으로 주입받기 위한 설정.
 *
 * <p>코드에서 LocalDate.now()를 직접 부르면 테스트에서 날짜를 고정할 수 없다. Clock을 주입받으면 테스트에서는
 * Clock.fixed(...)로 원하는 날짜를 만들 수 있다.
 */
@Configuration
public class ClockConfig {

    public static final ZoneId SERVICE_ZONE = ZoneId.of("Asia/Seoul");

    @Bean
    public Clock clock() {
        return Clock.system(SERVICE_ZONE);
    }
}
