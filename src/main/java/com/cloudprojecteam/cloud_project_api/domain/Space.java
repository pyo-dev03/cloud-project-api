package com.cloudprojecteam.cloud_project_api.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 공간의 위치, 이용 규칙, 시설 정보, 조사 의견을 하나의 행으로 관리합니다.
 *
 * <p>API 요청과 응답은 다섯 개 섹션으로 구성되지만 데이터베이스 저장 구조는 분리하지 않습니다.
 *
 * <p>섹션별 필드는 해당 섹션의 값 객체로 묶어 반환합니다. 응답 생성 과정에서 개별 필드를 반복해서 추출하지 않고
 * 섹션 단위로 사용할 수 있도록 하기 위한 구성입니다.
 *
 * <p>신규 공간은 공개 상태로 생성합니다. 등록 화면에는 공개 여부를 선택하는 항목이 없으며, 비공개 전환은 별도
 * API에서 처리합니다.
 *
 * <p>충전 가능한 테이블의 비율은 저장하지 않고 조회 시점에 계산하여 가장 가까운 정수로 반올림합니다. 사용자
 * 화면의 비율 표시와 정렬 점수에서 동일한 값을 사용하므로 계산 규칙을 한곳에서 관리합니다.
 */
@Entity
@Table(name = "spaces")
public class Space {

	private static final int PERCENT = 100;

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "building_id")
	private Building building;

	private String name;

	private int floor;

	@Column(name = "location_detail")
	private String locationDetail;

	@ElementCollection
	@CollectionTable(name = "space_purposes", joinColumns = @JoinColumn(name = "space_id"))
	@Column(name = "purpose")
	@Enumerated(EnumType.STRING)
	private Set<Purpose> purposes = new LinkedHashSet<>();

	@Column(name = "is_cafe")
	private boolean cafe;

	@Column(name = "talk_allowed")
	private boolean talkAllowed;

	@Column(name = "open_minute_of_day")
	private int openMinuteOfDay;

	@Column(name = "close_minute_of_day")
	private int closeMinuteOfDay;

	@Column(name = "noise_level")
	@Enumerated(EnumType.STRING)
	private NoiseLevel noiseLevel;

	@Column(name = "table_count")
	private int tableCount;

	@Column(name = "max_seats_per_table")
	private int maxSeatsPerTable;

	@Column(name = "chargeable_tables")
	private int chargeableTables;

	@Column(name = "free_wifi")
	private boolean freeWifi;

	private String pros;

	private String cons;

	private String note;

	@Column(name = "is_public")
	private boolean isPublic;

	protected Space() {
	}

	public static Space register(UUID id, Building building, SpaceLocation location, SpaceRules rules,
			SpaceFacilities facilities, SpaceImpressions impressions) {
		Space space = new Space();
		space.id = id;
		space.building = building;
		space.name = location.name();
		space.floor = location.floor();
		space.locationDetail = location.locationDetail();
		space.purposes = new LinkedHashSet<>(location.purposes());
		space.cafe = rules.cafe();
		space.talkAllowed = rules.talkAllowed();
		space.openMinuteOfDay = rules.openMinuteOfDay();
		space.closeMinuteOfDay = rules.closeMinuteOfDay();
		space.noiseLevel = rules.noiseLevel();
		space.tableCount = facilities.tableCount();
		space.maxSeatsPerTable = facilities.maxSeatsPerTable();
		space.chargeableTables = facilities.chargeableTables();
		space.freeWifi = facilities.freeWifi();
		space.pros = impressions.pros();
		space.cons = impressions.cons();
		space.note = impressions.note();
		space.isPublic = true;
		return space;
	}

	/**
	 * 위치 섹션을 교체합니다. 건물이 바뀌면 층이 새 건물의 층 범위에 포함되는지 호출부에서 먼저 검증합니다.
	 */
	public void changeLocation(Building building, SpaceLocation location) {
		this.building = building;
		this.name = location.name();
		this.floor = location.floor();
		this.locationDetail = location.locationDetail();
		this.purposes.clear();
		this.purposes.addAll(location.purposes());
	}

	public void changeRules(SpaceRules rules) {
		this.cafe = rules.cafe();
		this.talkAllowed = rules.talkAllowed();
		this.openMinuteOfDay = rules.openMinuteOfDay();
		this.closeMinuteOfDay = rules.closeMinuteOfDay();
		this.noiseLevel = rules.noiseLevel();
	}

	public void changeFacilities(SpaceFacilities facilities) {
		this.tableCount = facilities.tableCount();
		this.maxSeatsPerTable = facilities.maxSeatsPerTable();
		this.chargeableTables = facilities.chargeableTables();
		this.freeWifi = facilities.freeWifi();
	}

	public void changeImpressions(SpaceImpressions impressions) {
		this.pros = impressions.pros();
		this.cons = impressions.cons();
		this.note = impressions.note();
	}

	public void changeVisibility(boolean isPublic) {
		this.isPublic = isPublic;
	}

	public UUID getId() {
		return this.id;
	}

	public Building getBuilding() {
		return this.building;
	}

	public boolean isPublic() {
		return this.isPublic;
	}

	public SpaceLocation location() {
		return new SpaceLocation(this.name, this.floor, this.locationDetail, Set.copyOf(this.purposes));
	}

	public SpaceRules rules() {
		return new SpaceRules(this.cafe, this.talkAllowed, this.openMinuteOfDay, this.closeMinuteOfDay,
				this.noiseLevel);
	}

	public SpaceFacilities facilities() {
		return new SpaceFacilities(this.tableCount, this.maxSeatsPerTable, this.chargeableTables, this.freeWifi);
	}

	public SpaceImpressions impressions() {
		return new SpaceImpressions(this.pros, this.cons, this.note);
	}

	public int chargeableRatio() {
		return BigDecimal.valueOf((long) this.chargeableTables * PERCENT)
				.divide(BigDecimal.valueOf(this.tableCount), 0, RoundingMode.HALF_UP)
				.intValue();
	}

}
