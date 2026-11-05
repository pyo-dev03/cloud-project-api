package com.cloudprojecteam.cloud_project_api.common;

/**
 * 검증된 관리자 세션의 이메일을 보관합니다. 관리자 식별자로 이메일을 사용하므로 별도의 계정 정보는 포함하지
 * 않습니다.
 */
public record AdminSession(String email) {
}
