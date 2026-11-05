package com.cloudprojecteam.cloud_project_api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * 사진 저장에 사용하는 S3 클라이언트를 등록합니다.
 *
 * <p>AWS 자격 증명은 서버 인스턴스에 부여된 권한을 사용하므로 별도로 주입하지 않습니다. 리전은 명시적인
 * 설정값으로 지정하여 실행 환경의 자동 탐색 결과에 의존하지 않도록 합니다.
 *
 * <p>HTTP 통신에는 동기 방식의 경량 클라이언트를 사용합니다. 사진 업로드는 동시 실행 건수를 제한하는 저빈도
 * 작업이므로 별도의 비동기 클라이언트를 사용하지 않습니다.
 */
@Configuration
public class S3ClientConfig {

	@Bean
	S3Client s3Client(@Value("${aws.region}") String region) {
		return S3Client.builder()
				.region(Region.of(region))
				.httpClientBuilder(UrlConnectionHttpClient.builder())
				.build();
	}

}
