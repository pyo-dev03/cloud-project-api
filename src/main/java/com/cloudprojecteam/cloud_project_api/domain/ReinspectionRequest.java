package com.cloudprojecteam.cloud_project_api.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 사용자가 등록한 재조사 요청을 나타냅니다.
 *
 * <p>처리 결과가 연결되지 않은 요청을 처리 대기 상태로 판단합니다.
 *
 * <p>같은 기기는 한 공간에 처리 대기 중인 요청을 하나만 가질 수 있습니다. 기기 식별자는 이 제한을 판단하는 데만
 * 사용합니다.
 *
 * <p>요청자를 식별할 수 있는 정보는 조회 대상에 포함하지 않습니다. 관리자 응답에도 요청자 식별 정보를 노출하지
 * 않도록 정의한 API 명세를 따릅니다.
 */
@Entity
@Table(name = "reinspection_requests")
public class ReinspectionRequest {

	@Id
	private UUID id;

	@Column(name = "space_id")
	private UUID spaceId;

	@Column(name = "device_id")
	private UUID deviceId;

	private String detail;

	@Column(name = "result_id")
	private UUID resultId;

	@Column(name = "created_at")
	private OffsetDateTime createdAt;

	@Column(name = "updated_at")
	private OffsetDateTime updatedAt;

	@ElementCollection
	@CollectionTable(name = "reinspection_request_categories", joinColumns = @JoinColumn(name = "request_id"))
	@Column(name = "category")
	@Enumerated(EnumType.STRING)
	private Set<ReinspectionCategory> categories = new LinkedHashSet<>();

	protected ReinspectionRequest() {
	}

	public static ReinspectionRequest create(UUID id, UUID spaceId, UUID deviceId, Set<ReinspectionCategory> categories,
			String detail, OffsetDateTime createdAt) {
		ReinspectionRequest request = new ReinspectionRequest();
		request.id = id;
		request.spaceId = spaceId;
		request.deviceId = deviceId;
		request.categories = new LinkedHashSet<>(categories);
		request.detail = detail;
		request.createdAt = createdAt;
		request.updatedAt = createdAt;
		return request;
	}

	/**
	 * 처리 대기 중인 요청의 항목과 상세 내용을 모두 교체합니다. 요청 식별자와 최초 접수 시각은 유지합니다.
	 */
	public void replace(Set<ReinspectionCategory> categories, String detail, OffsetDateTime updatedAt) {
		this.categories.clear();
		this.categories.addAll(categories);
		this.detail = detail;
		this.updatedAt = updatedAt;
	}

	/**
	 * 요청을 처리 결과에 연결하여 처리 완료 상태로 바꿉니다.
	 */
	public void resolve(UUID resultId, OffsetDateTime resolvedAt) {
		this.resultId = resultId;
		this.updatedAt = resolvedAt;
	}

	public UUID getId() {
		return this.id;
	}

	public UUID getResultId() {
		return this.resultId;
	}

	public String getDetail() {
		return this.detail;
	}

	public OffsetDateTime getCreatedAt() {
		return this.createdAt;
	}

	public Set<ReinspectionCategory> getCategories() {
		return Set.copyOf(this.categories);
	}

}
