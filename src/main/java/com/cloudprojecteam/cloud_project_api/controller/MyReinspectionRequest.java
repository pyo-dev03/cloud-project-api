package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.ReinspectionCategory;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.hibernate.validator.constraints.UniqueElements;

/**
 * 재조사 요청 저장 요청 모델입니다.
 *
 * <p>항목은 집합이 아닌 목록으로 받아 중복을 검증합니다. 집합으로 받으면 중복이 조용히 합쳐져 명세에서 정의한 검증
 * 실패 응답을 반환할 수 없기 때문입니다.
 */
public record MyReinspectionRequest(
		@NotEmpty(message = "must contain at least 1 item") @UniqueElements(
				message = "must not contain duplicates") List<@NotNull ReinspectionCategory> categories,
		@Size(max = 300, message = "must be at most 300 characters") String detail) {
}
