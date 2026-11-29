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
	// Google 클라이언트 라이브러리가 전이 의존성으로 가져오는 Guava 버전에 알려진 취약점(CVE-2026-102554)이 있어 수정된
	// 버전을 사용하도록 제약을 설정합니다.
	//
	// 상위 라이브러리가 수정 버전 이상의 Guava를 사용하도록 업데이트되면 이 제약을 제거합니다.
	constraints {
		implementation("com.google.guava:guava:33.7.2-jre")
	}
	// WebP 변환과 사진 저장에 필요한 라이브러리를 추가합니다.
	//
	// Java 표준 이미지 입출력 기능은 WebP 쓰기를 지원하지 않으므로 외부 플러그인을 사용합니다. 선택한 플러그인은
	// x86_64와 aarch64용 네이티브 라이브러리를 모두 포함하므로 운영 서버와 개발 환경에서 별도 설치 없이 사용할 수
	// 있습니다. Kotlin 표준 라이브러리도 전이 의존성으로 포함되지만 플러그인 내부에서 실제로 사용하므로 제외하지
	// 않습니다.
	//
	// 반면 업로드된 이미지를 읽을 때는 순수 Java로 구현된 WebP 읽기 플러그인을 사용합니다. 관리자가 업로드한
	// 파일은 검증 전까지 신뢰할 수 없는 입력이므로 네이티브 코드 대신 Java 코드로 해석합니다.
	//
	// 객체 저장소 연동에는 AWS SDK를 사용하며, 동기 방식의 경량 HTTP 클라이언트만 선언합니다. 기본 전이 의존성에
	// 포함되는 비동기 HTTP 클라이언트 두 개는 사용하지 않으므로 제외합니다.
	implementation(platform("software.amazon.awssdk:bom:2.46.7"))
	implementation("software.amazon.awssdk:s3") {
		exclude(group = "software.amazon.awssdk", module = "netty-nio-client")
		exclude(group = "software.amazon.awssdk", module = "apache5-client")
	}
	implementation("software.amazon.awssdk:url-connection-client")
	implementation("com.github.usefulness:webp-imageio:0.10.0")
	implementation("com.twelvemonkeys.imageio:imageio-webp:3.12.0")
	// 업로드된 이미지의 EXIF 방향 태그를 읽는 데 사용합니다.
	//
	// Java 표준 이미지 입출력 기능은 이미지를 읽을 때 방향 태그를 적용하지 않습니다. 순수 Java로 구현된 라이브러리라
	// 신뢰할 수 없는 입력을 해석하는 데에도 사용할 수 있습니다.
	implementation("com.drewnoakes:metadata-extractor:2.19.0")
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
	// 관리자 인증 설정값 3개는 운영 환경에서 파라미터 저장소를 통해 주입하며,
	// 저장소에는 기본값을 정의하지 않습니다. 따라서 로컬 실행 시 실행 인자로 전달합니다.
	//
	// Google 클라이언트 ID는 운영 환경과 동일한 값을 사용합니다.
	// 클라이언트 ID는 브라우저에 노출되는 공개 값이므로 저장소에서 관리해도 무방하며,
	// 실제 Google 계정으로 발급받은 ID 토큰을 검증하려면 클라이언트 ID가 일치해야 합니다.
	//
	// 관리자 허용 목록과 세션 서명 키는 로컬 실행 전용 값을 사용합니다.
	// 본인 계정으로 로그인을 테스트하려면 실행 인자의 허용 목록에 해당 계정을 임시로 추가하고,
	// 변경 사항은 커밋하지 않습니다.
	args(
		"--springdoc.swagger-ui.enabled=true",
		"--admin.google-client-id=273043781488-i77ccsr0tqi878plo8sa2at2o7l5c0cf.apps.googleusercontent.com",
		"--admin.allowed-admins=Local Admin:local-admin@example.com",
		"--session.admin-signing-key=local-development-only-admin-signing-key",
		"--photo.bucket=local-photo-bucket",
		"--photo.cdn-domain=localhost",
		"--aws.region=ap-northeast-2",
	)
}
