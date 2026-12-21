package br.com.cashbackapi;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(ConfiguracaoTestcontainers.class)
@SpringBootTest
class CashbackapiApplicationTests {

	@Test
	void contextLoads() {
	}

}
