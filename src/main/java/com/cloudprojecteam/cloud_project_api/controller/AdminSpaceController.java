package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.service.AdminSpaceDetailView;
import com.cloudprojecteam.cloud_project_api.service.AdminSpaceQueryService;
import com.cloudprojecteam.cloud_project_api.service.SpaceRegistrationService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자용 공간 목록 조회, 상세 조회, 공간 등록 요청을 처리합니다.
 *
 * <p>응답 모델 조립은 컨트롤러 계층에서 담당합니다. 서비스는 공간과 연관 데이터를 반환하며, 사진의 공개 URL은
 * 별도의 URL 생성기를 사용하여 구성합니다.
 */
@RestController
public class AdminSpaceController {

	private static final String SPACE_PATH = "/api/admin/spaces";

	private final AdminSpaceQueryService adminSpaceQueryService;

	private final SpaceRegistrationService spaceRegistrationService;

	private final PhotoUrlFactory photoUrlFactory;

	AdminSpaceController(AdminSpaceQueryService adminSpaceQueryService,
			SpaceRegistrationService spaceRegistrationService, PhotoUrlFactory photoUrlFactory) {
		this.adminSpaceQueryService = adminSpaceQueryService;
		this.spaceRegistrationService = spaceRegistrationService;
		this.photoUrlFactory = photoUrlFactory;
	}

	@GetMapping(SPACE_PATH)
	SpaceListResponse listSpaces() {
		return new SpaceListResponse(this.adminSpaceQueryService.findAllSummaries()
				.stream()
				.map(AdminSpaceSummary::from)
				.toList());
	}

	@PostMapping(SPACE_PATH)
	ResponseEntity<AdminSpace> createSpace(@Valid @RequestBody SpaceCreateRequest request) {
		AdminSpaceDetailView view = this.spaceRegistrationService.register(request.toRegistration());
		return ResponseEntity.created(URI.create(SPACE_PATH + "/" + view.space().getId()))
				.body(AdminSpace.of(view, this.photoUrlFactory));
	}

	@GetMapping(SPACE_PATH + "/{spaceId}")
	AdminSpace getSpace(@PathVariable UUID spaceId) {
		return AdminSpace.of(this.adminSpaceQueryService.findDetail(spaceId), this.photoUrlFactory);
	}

}
