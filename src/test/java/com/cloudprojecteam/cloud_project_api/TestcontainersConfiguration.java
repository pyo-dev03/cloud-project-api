package com.cloudprojecteam.cloud_project_api;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * 테스트와 로컬 실행에서 사용할 PostgreSQL 컨테이너를 등록합니다.
 *
 * <p>{@code @ServiceConnection}이 컨테이너의 접속 정보를 Spring Boot 데이터 소스에 자동으로 연결하므로 테스트
 * 코드에 접속 주소와 계정을 별도로 설정하지 않습니다.
 *
 * <p>PostgreSQL 이미지 태그는 운영 DB로 사용했던 RDS의 PostgreSQL 버전과 동일하게 고정합니다. {@code latest}
 * 태그를 사용하면 이미지 업데이트에 따라 마이그레이션 검증 결과가 달라질 수 있기 때문입니다.
 */
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		return new PostgreSQLContainer(DockerImageName.parse("postgres:18.6"));
	}

}
