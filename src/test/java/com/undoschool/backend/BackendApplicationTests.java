package com.undoschool.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.bootstrap.enabled=false")
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
