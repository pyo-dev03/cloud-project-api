package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.service.BuildingQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 사용자용 건물 목록을 조회합니다.
 *
 * <p>인증이 필요 없는 공개 API이므로 세션 쿠키를 읽거나 발급하지 않습니다. 가장 가까운 건물 계산과 건물명 검색은
 * 클라이언트에서 처리하므로 서버는 건물 목록만 반환합니다.
 */
@RestController
public class BuildingController {

	private final BuildingQueryService buildingQueryService;

	BuildingController(BuildingQueryService buildingQueryService) {
		this.buildingQueryService = buildingQueryService;
	}

	@GetMapping("/api/buildings")
	BuildingListResponse listBuildings() {
		return new BuildingListResponse(this.buildingQueryService.findAllWithPublicSpace()
				.stream()
				.map(BuildingInfo::from)
				.toList());
	}

}
