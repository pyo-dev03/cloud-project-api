package com.cloudprojecteam.cloud_project_api;

import org.springframework.boot.SpringApplication;

/**
 * 로컬 개발 환경에서 애플리케이션을 실행하기 위한 진입점입니다.
 *
 * <p>{@code bootTestRun} 작업으로 실행하며, 테스트와 동일한 PostgreSQL 컨테이너가 함께 실행되므로 데이터베이스
 * 접속 정보를 환경 변수로 설정하지 않아도 서버를 기동할 수 있습니다.
 *
 * <p>별도로 준비한 데이터베이스에 연결하려면 {@code bootRun} 작업을 사용하고, 접속 정보를 환경 변수로 전달합니다.
 */
public class TestCloudProjectApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(CloudProjectApiApplication::main)
				.with(TestcontainersConfiguration.class)
				.run(args);
	}

}
