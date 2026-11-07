package com.cloudprojecteam.cloud_project_api.controller;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Range;

/**
 * 별점과 후기 저장 요청 모델입니다. 별점만 등록하는 경우 후기 내용에 빈 값을 전달합니다.
 *
 * <p>후기 내용의 앞뒤 공백은 공통 모듈에서 제거하며, 공백만 입력하면 빈 값으로 처리합니다.
 */
public record ReviewRequest(@NotNull @Range(min = 1, max = 5) Integer rating,
		@Size(max = 200, message = "must be at most 200 characters") String comment) {
}
