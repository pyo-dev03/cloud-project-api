package com.cloudprojecteam.cloud_project_api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * 업로드된 사진의 정보와 공간 연결 상태를 관리합니다.
 *
 * <p>사진은 공간보다 먼저 생성되므로 공간에 연결되지 않은 상태를 허용합니다. 연결되지 않은 사진에는 삭제 예정
 * 시각을 설정합니다.
 *
 * <p>사진을 공간에 연결하면 삭제 예정 시각을 제거하고, 연결을 해제하면 다시 설정해야 합니다. 공간 연결 정보와
 * 삭제 예정 시각이 모두 없는 상태는 데이터베이스 제약으로 방지합니다.
 */
@Entity
@Table(name = "photos")
public class Photo {

	@Id
	private UUID id;

	@Column(name = "space_id")
	private UUID spaceId;

	@Enumerated(EnumType.STRING)
	private PhotoRole role;

	@Column(name = "sort_order")
	private Integer sortOrder;

	@Column(name = "object_key")
	private String objectKey;

	@Column(name = "expires_at")
	private OffsetDateTime expiresAt;

	@Column(name = "created_at")
	private OffsetDateTime createdAt;

	protected Photo() {
	}

	private Photo(UUID id, String objectKey, OffsetDateTime createdAt, OffsetDateTime expiresAt) {
		this.id = id;
		this.objectKey = objectKey;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
	}

	public static Photo uploaded(UUID id, String objectKey, OffsetDateTime uploadedAt, OffsetDateTime expiresAt) {
		return new Photo(id, objectKey, uploadedAt, expiresAt);
	}

	public UUID getId() {
		return this.id;
	}

	public UUID getSpaceId() {
		return this.spaceId;
	}

	public PhotoRole getRole() {
		return this.role;
	}

	public Integer getSortOrder() {
		return this.sortOrder;
	}

	public String getObjectKey() {
		return this.objectKey;
	}

	public OffsetDateTime getExpiresAt() {
		return this.expiresAt;
	}

}
