package com.cloudprojecteam.cloud_project_api.controller;

import jakarta.validation.constraints.NotNull;

/**
 * 공개 상태 전환 요청 모델입니다. 기본값을 적용하지 않으므로 공개 여부를 반드시 전달해야 합니다.
 */
public record VisibilityRequest(@NotNull Boolean isPublic) {
}
