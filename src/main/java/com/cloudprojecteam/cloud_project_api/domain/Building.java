package com.cloudprojecteam.cloud_project_api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * 국제캠퍼스의 건물 정보를 나타냅니다.
 *
 * <p>별도의 건물 관리 화면을 제공하지 않으므로 초기 데이터 마이그레이션으로 등록한 건물 정보를 조회하는
 * 용도로만 사용합니다.
 *
 * <p>건물의 층 범위는 공간 등록 시 선택한 층이 유효한지 검증하는 데 사용합니다. 0층은 층 범위에 포함되더라도
 * 허용하지 않습니다.
 */
@Entity
@Table(name = "buildings")
public class Building {

	@Id
	private UUID id;

	private String name;

	private double lat;

	private double lng;

	@Column(name = "floor_min")
	private int floorMin;

	@Column(name = "floor_max")
	private int floorMax;

	protected Building() {
	}

	public UUID getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	public double getLat() {
		return this.lat;
	}

	public double getLng() {
		return this.lng;
	}

	public int getFloorMin() {
		return this.floorMin;
	}

	public int getFloorMax() {
		return this.floorMax;
	}

	public boolean containsFloor(int floor) {
		return floor != 0 && floor >= this.floorMin && floor <= this.floorMax;
	}

}
