package com.cloudprojecteam.cloud_project_api.controller;

/**
 * 관리자 내 정보 조회 API의 응답 본문입니다. 현재 세션에서 확인한 관리자 정보를 포함합니다.
 *
 * <p>로그인 응답과 본문 구조는 동일하지만 응답 모델은 별도로 정의합니다. 오퍼레이션별로 응답 모델을 분리하여 한쪽에
 * 필드가 추가되더라도 다른 API의 응답 계약이 변경되지 않도록 합니다.
 */
public record CurrentAdminResponse(AdminInfo admin) {
}
