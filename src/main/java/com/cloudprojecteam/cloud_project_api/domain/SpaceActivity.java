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
 * 공간에서 발생한 작업 이력을 기록합니다.
 *
 * <p>화면에 표시하는 최초 조사 시각과 최근 수정 시각은 공간 테이블에 별도로 저장하지 않고 작업 이력에서
 * 계산합니다.
 *
 * <p>작업자의 이메일과 이름을 함께 저장합니다. 관리자가 허용 목록에서 제외된 이후에도 당시 작업자 이름을
 * 유지하기 위한 구성입니다.
 *
 * <p>공간 등록 시 기록하는 작업자는 요청에 포함된 조사자이며, 현재 세션으로 인증된 관리자와는 구분합니다.
 */
@Entity
@Table(name = "space_activities")
public class SpaceActivity {

	@Id
	private UUID id;

	@Column(name = "space_id")
	private UUID spaceId;

	@Enumerated(EnumType.STRING)
	private SpaceActivityType type;

	@Enumerated(EnumType.STRING)
	private SpaceSection section;

	@Column(name = "admin_email")
	private String adminEmail;

	@Column(name = "admin_name")
	private String adminName;

	@Column(name = "occurred_at")
	private OffsetDateTime occurredAt;

	protected SpaceActivity() {
	}

	public static SpaceActivity firstSurvey(UUID id, UUID spaceId, Admin surveyor, OffsetDateTime occurredAt) {
		SpaceActivity activity = new SpaceActivity();
		activity.id = id;
		activity.spaceId = spaceId;
		activity.type = SpaceActivityType.FIRST_SURVEY;
		activity.adminEmail = surveyor.email();
		activity.adminName = surveyor.name();
		activity.occurredAt = occurredAt;
		return activity;
	}

	/**
	 * 섹션 수정 이력을 생성합니다. 작업자는 요청 본문이 아닌 현재 세션으로 인증된 관리자입니다.
	 */
	public static SpaceActivity sectionUpdate(UUID id, UUID spaceId, SpaceSection section, Admin admin,
			OffsetDateTime occurredAt) {
		SpaceActivity activity = new SpaceActivity();
		activity.id = id;
		activity.spaceId = spaceId;
		activity.type = SpaceActivityType.SECTION_UPDATE;
		activity.section = section;
		activity.adminEmail = admin.email();
		activity.adminName = admin.name();
		activity.occurredAt = occurredAt;
		return activity;
	}

	/**
	 * 공개 상태 변경 이력을 생성합니다. 최근 수정 시각 계산에서는 제외되는 작업입니다.
	 */
	public static SpaceActivity visibilityChange(UUID id, UUID spaceId, Admin admin, OffsetDateTime occurredAt) {
		SpaceActivity activity = new SpaceActivity();
		activity.id = id;
		activity.spaceId = spaceId;
		activity.type = SpaceActivityType.VISIBILITY_CHANGE;
		activity.adminEmail = admin.email();
		activity.adminName = admin.name();
		activity.occurredAt = occurredAt;
		return activity;
	}

	/**
	 * 재조사 처리 이력을 생성합니다. 작업자는 현재 세션으로 인증된 관리자입니다.
	 */
	public static SpaceActivity reinspectionResolve(UUID id, UUID spaceId, Admin admin, OffsetDateTime occurredAt) {
		SpaceActivity activity = new SpaceActivity();
		activity.id = id;
		activity.spaceId = spaceId;
		activity.type = SpaceActivityType.REINSPECTION_RESOLVE;
		activity.adminEmail = admin.email();
		activity.adminName = admin.name();
		activity.occurredAt = occurredAt;
		return activity;
	}

	public SpaceActivityType getType() {
		return this.type;
	}

	public String getAdminEmail() {
		return this.adminEmail;
	}

	public String getAdminName() {
		return this.adminName;
	}

	public OffsetDateTime getOccurredAt() {
		return this.occurredAt;
	}

}
