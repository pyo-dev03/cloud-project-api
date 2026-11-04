plugins {
	java
	id("org.springframework.boot") version "4.1.2"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.cloudprojecteam"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.0")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.flywaydb:flyway-database-postgresql")
	// Google 공식 클라이언트 라이브러리를 사용하여 ID 토큰을 검증합니다.
	//
	// 라이브러리가 토큰의 서명, 발급 대상, 발급자, 만료 여부를 검증하며, Google 공개키 조회와 캐시 관리도
	// 담당합니다. Google 공식 문서에서도 운영 환경에서는 토큰 검증을 직접 구현하기보다 클라이언트 라이브러리를
	// 사용하도록 권장합니다.
	implementation("com.google.api-client:google-api-client:2.7.2")
	implementation("com.google.http-client:google-http-client-gson:1.46.3")
	runtimeOnly("org.postgresql:postgresql")
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testImplementation("io.swagger.parser.v3:swagger-parser:2.1.48")
	testImplementation("org.springframework.boot:spring-boot-testcontainers")
	testImplementation("org.testcontainers:testcontainers-postgresql")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

// 로컬 실행 시 Swagger UI를 사용할 수 있도록 `bootRun`과 `bootTestRun`에 동일한 활성화 인자를 적용합니다.
//
// 두 작업의 설정을 일치시켜 실행 방법에 따라 API 문서 제공 여부가 달라지지 않도록 합니다.
tasks.withType<org.springframework.boot.gradle.tasks.run.BootRun>().configureEach {
	// 로컬 실행에 필요한 관리자 인증 설정값을 전달합니다.
	//
	// 해당 설정값 3개는 운영 환경에서 파라미터 저장소를 통해 주입하며, 저장소에 기본값을 두지 않습니다. 따라서
	// 로컬 실행에서는 실행 인자로 임시 값을 전달합니다.
	//
	// 이때 사용하는 세션 서명 키는 로컬 실행 전용이며, 운영 환경에서는 파라미터 저장소에 등록된 키를 사용합니다.
	args(
		"--springdoc.swagger-ui.enabled=true",
		"--admin.google-client-id=local-google-client-id",
		"--admin.allowed-admins=Local Admin:local-admin@example.com",
		"--session.admin-signing-key=local-development-only-admin-signing-key",
	)
}
