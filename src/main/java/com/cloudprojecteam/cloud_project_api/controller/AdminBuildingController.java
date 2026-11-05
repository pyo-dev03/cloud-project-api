package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.service.BuildingQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자용 건물 목록을 조회합니다.
 *
 * <p>층 선택 목록은 클라이언트가 건물 응답에 포함된 층 범위를 기준으로 구성하므로 별도의 층 조회 API는 제공하지
 * 않습니다.
 */
@RestController
public class AdminBuildingController {

	private final BuildingQueryService buildingQueryService;

	AdminBuildingController(BuildingQueryService buildingQueryService) {
		this.buildingQueryService = buildingQueryService;
	}

	@GetMapping("/api/admin/buildings")
	BuildingListResponse listBuildings() {
		return new BuildingListResponse(this.buildingQueryService.findAll()
				.stream()
				.map(BuildingInfo::from)
				.toList());
	}

}
