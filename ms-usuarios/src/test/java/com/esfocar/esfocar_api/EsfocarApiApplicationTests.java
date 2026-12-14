package com.esfocar.esfocar_api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:msusuarios;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"jwt.secret=c2VjcmV0LWRlLXBydWViYS1leHBlcmltZW50YWwtMzItYmFzZTY0",
		"ms.usuarios.internal-token=test-service-token"
})
class EsfocarApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
