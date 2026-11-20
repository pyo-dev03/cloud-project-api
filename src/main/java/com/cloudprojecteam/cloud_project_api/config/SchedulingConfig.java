package com.cloudprojecteam.cloud_project_api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 주기 실행 기능을 활성화합니다. 공간에 연결되지 않은 사진과 만료된 요청 횟수 기록을 정리하는 데 사용합니다.
 *
 * <p>별도의 실행 조정 장치 없이 모든 인스턴스에서 작업을 실행합니다. 각 작업은 여러 인스턴스에서 동시에 실행해도 동일한
 * 결과가 나오도록 구현합니다.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
