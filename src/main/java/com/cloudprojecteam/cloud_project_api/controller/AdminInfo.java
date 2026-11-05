package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Admin;

/**
 * API 명세에 정의된 관리자 스키마에 대응하는 응답 모델입니다. 로그인 응답과 내 정보 조회 응답에서 공통으로 사용합니다.
 *
 * <p>오퍼레이션별 응답 본문 모델과 구분하기 위해 이름에 {@code Response}를 사용하지 않습니다. 응답 본문 모델은 각
 * 오퍼레이션에서 별도로 정의하며, 이 모델은 두 응답이 공유하는 관리자 정보 필드만 표현합니다.
 *
 * <p>관리자 이름은 Google 프로필이 아닌 허용 목록에 등록된 값을 사용합니다.
 */
public record AdminInfo(String name, String email) {

	public static AdminInfo from(Admin admin) {
		return new AdminInfo(admin.name(), admin.email());
	}

}
