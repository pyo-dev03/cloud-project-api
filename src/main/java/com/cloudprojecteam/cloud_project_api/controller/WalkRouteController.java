package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.PlaceQuery;
import com.cloudprojecteam.cloud_project_api.domain.WalkRoute;
import com.cloudprojecteam.cloud_project_api.service.WalkRouteService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 도보 경로 조회 요청을 처리합니다.
 *
 * <p>외부 지도 서비스의 키가 클라이언트에 노출되지 않도록 서버에서 대신 호출합니다. 인증이 필요 없는 공개 API이므로
 * 세션 쿠키를 읽거나 발급하지 않습니다.
 */
@RestController
public class WalkRouteController {

	private final WalkRouteService walkRouteService;

	WalkRouteController(WalkRouteService walkRouteService) {
		this.walkRouteService = walkRouteService;
	}

	@GetMapping("/api/routes/walk")
	WalkRouteResponse getWalkRoute(
			@RequestParam(required = false) @NotNull @Pattern(regexp = PlaceQuery.PATTERN,
					message = PlaceQuery.PATTERN_MESSAGE) @CoordinatesInRange String origin,
			@RequestParam(required = false) @NotNull @Pattern(regexp = PlaceQuery.PATTERN,
					message = PlaceQuery.PATTERN_MESSAGE) @CoordinatesInRange String destination) {
		WalkRoute route = this.walkRouteService.find(PlaceQuery.parse(origin), PlaceQuery.parse(destination));
		return new WalkRouteResponse(route.distanceMeters(), route.walkMinutes(), route.path(), route.approximate());
	}

}
