package com.cloudprojecteam.cloud_project_api.common;

import java.util.UUID;

/**
 * 세션 쿠키에서 확인한 기기 식별자를 나타냅니다. 사용자 계정을 관리하지 않으므로 별점과 재조사 요청의 중복 등록을
 * 제한하는 용도로만 사용합니다. 요청자 정보는 API 응답에 포함하지 않습니다.
 */
public record DeviceSession(UUID deviceId) {
}
