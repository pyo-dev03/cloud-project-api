package com.cloudprojecteam.cloud_project_api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * 관리자가 재조사 요청을 처리하고 사용자에게 공개한 확인 결과를 나타냅니다.
 *
 * <p>결과의 재조사 항목은 저장하지 않고, 결과에 연결된 재조사 요청의 항목을 조회 시점에 합쳐 계산합니다. 같은
 * 정보를 두 곳에 저장하면 서로 달라질 수 있기 때문입니다.
 */
@Entity
@Table(name = "reinspection_results")
public class ReinspectionResult {

	@Id
	private UUID id;

	@Column(name = "space_id")
	private UUID spaceId;

	private String result;

	@Column(name = "resolved_at")
	private OffsetDateTime resolvedAt;

	protected ReinspectionResult() {
	}

	public static ReinspectionResult create(UUID id, UUID spaceId, String result, OffsetDateTime resolvedAt) {
		ReinspectionResult reinspectionResult = new ReinspectionResult();
		reinspectionResult.id = id;
		reinspectionResult.spaceId = spaceId;
		reinspectionResult.result = result;
		reinspectionResult.resolvedAt = resolvedAt;
		return reinspectionResult;
	}

	public UUID getId() {
		return this.id;
	}

	public UUID getSpaceId() {
		return this.spaceId;
	}

	public String getResult() {
		return this.result;
	}

	public OffsetDateTime getResolvedAt() {
		return this.resolvedAt;
	}

}
