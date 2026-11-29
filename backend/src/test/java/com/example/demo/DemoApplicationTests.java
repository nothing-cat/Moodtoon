package com.example.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

// 실제 DB 연결 확인은 접속 정보를 설정한 실행에서만 수행합니다.
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_URL", matches = ".+")
@SpringBootTest
class DemoApplicationTests {

	@Test
	void contextLoads() {
	}

}
