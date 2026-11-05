package com.cloudprojecteam.cloud_project_api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 주기 실행 기능을 활성화합니다. 공간에 연결되지 않은 사진을 정리하는 작업에 사용합니다.
 *
 * <p>현재는 단일 서버 환경이므로 중복 실행을 방지하는 별도 장치를 두지 않습니다. 다중 인스턴스 환경으로 전환할
 * 때는 한 인스턴스에서만 작업을 실행하도록 제어해야 합니다.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
