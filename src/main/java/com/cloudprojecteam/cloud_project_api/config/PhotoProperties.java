package com.cloudprojecteam.cloud_project_api.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 사진 업로드와 저장에 필요한 설정값을 관리합니다. 객체 저장소 이름, 콘텐츠 전송 도메인, 픽셀 수 상한, 최대
 * 동시 변환 건수, 대기 시간으로 구성됩니다.
 *
 * <p>객체 저장소 이름과 콘텐츠 전송 도메인은 환경마다 달라지므로 기본값을 두지 않고 외부 설정으로 주입합니다.
 * 운영 환경에서는 파라미터 저장소에서 조회한 값을 환경 변수로 전달합니다.
 */
@ConfigurationProperties(prefix = "photo")
public record PhotoProperties(String bucket, String cdnDomain, long maxPixels, int maxConcurrentProcessing,
		Duration queueTimeout) {
}
