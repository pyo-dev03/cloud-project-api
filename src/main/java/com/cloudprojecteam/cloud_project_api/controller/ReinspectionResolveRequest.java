package com.cloudprojecteam.cloud_project_api.controller;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 재조사 요청 처리 요청 모델입니다. 비공개 전환 여부는 기본값을 적용하지 않으므로 반드시 전달해야 합니다.
 *
 * <p>확인 결과의 앞뒤 공백은 공통 모듈에서 제거하며, 공백만 입력하면 값이 없는 것으로 처리합니다. 명세는 공백 제거
 * 후 길이를 1~200자로 정하므로, 값이 없을 때도 길이 오류와 같은 사유로 응답합니다.
 */
public record ReinspectionResolveRequest(
		@NotNull(message = "length must be between 1 and 200") @Size(min = 1, max = 200,
				message = "length must be between 1 and 200") String result,
		@NotNull Boolean makePrivate) {
}
