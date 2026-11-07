package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.service.SpaceQueryService;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 사용자용 공간 조회 요청을 처리합니다.
 *
 * <p>새로고침이나 탭 복구로 화면 상태가 초기화된 경우에 사용합니다. 일반적인 화면 이동에서는 공간 검색 응답을
 * 재사용합니다. 인증이 필요 없는 공개 API이므로 세션 쿠키를 읽거나 발급하지 않습니다.
 */
@RestController
public class SpaceController {

	private final SpaceQueryService spaceQueryService;

	private final PhotoUrlFactory photoUrlFactory;

	SpaceController(SpaceQueryService spaceQueryService, PhotoUrlFactory photoUrlFactory) {
		this.spaceQueryService = spaceQueryService;
		this.photoUrlFactory = photoUrlFactory;
	}

	@GetMapping("/api/spaces/{spaceId}")
	SpaceInfo getSpace(@PathVariable UUID spaceId) {
		return SpaceInfo.of(this.spaceQueryService.findPublic(spaceId), this.photoUrlFactory);
	}

}
