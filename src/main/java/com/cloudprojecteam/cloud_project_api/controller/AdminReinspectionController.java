package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.domain.Admin;
import com.cloudprojecteam.cloud_project_api.service.ReinspectionResolveService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 재조사 요청을 일괄 처리합니다.
 *
 * <p>생성한 확인 결과는 관리자 응답에 포함하지 않고 사용자용 공간 조회를 통해서만 공개합니다. 처리에 성공하면 갱신된
 * 관리자용 공간 전체 정보를 반환합니다.
 */
@RestController
public class AdminReinspectionController {

	private final ReinspectionResolveService reinspectionResolveService;

	private final PhotoUrlFactory photoUrlFactory;

	AdminReinspectionController(ReinspectionResolveService reinspectionResolveService,
			PhotoUrlFactory photoUrlFactory) {
		this.reinspectionResolveService = reinspectionResolveService;
		this.photoUrlFactory = photoUrlFactory;
	}

	@PostMapping("/api/admin/spaces/{spaceId}/reinspections/resolve")
	AdminSpace resolveReinspections(@PathVariable UUID spaceId, @Valid @RequestBody ReinspectionResolveRequest request,
			Admin admin) {
		return AdminSpace.of(
				this.reinspectionResolveService.resolve(spaceId, request.result(), request.makePrivate(), admin),
				this.photoUrlFactory);
	}

}
