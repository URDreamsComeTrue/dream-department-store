package com.mongsang.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** {@code @Scheduled} 작업(경매 자동 마감)을 켠다. 스레드는 스프링이 만들고 앱이 꺼질 때 함께 정리한다 */
@Configuration
@EnableScheduling
public class SchedulingConfig {}
