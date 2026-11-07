package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.ReinspectionCategory;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionRequest;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 처리 대기 중인 재조사 요청입니다. 요청자를 식별할 수 있는 정보는 포함하지 않습니다.
 *
 * <p>항목은 열거값 정의 순서로 정렬합니다. 저장된 항목의 순서가 보장되지 않으므로 응답마다 순서가 달라지지 않도록
 * 하기 위한 처리입니다.
 */
public record ReinspectionRequestInfo(UUID id, List<ReinspectionCategory> categories, String detail,
		OffsetDateTime createdAt) {

	public static ReinspectionRequestInfo from(ReinspectionRequest request) {
		List<ReinspectionCategory> categories = request.getCategories()
				.stream()
				.sorted(Comparator.naturalOrder())
				.toList();
		return new ReinspectionRequestInfo(request.getId(), categories, request.getDetail(), request.getCreatedAt());
	}

}
