package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.controller.SpaceCreateRequest.FacilitiesRequest;
import com.cloudprojecteam.cloud_project_api.controller.SpaceCreateRequest.ImpressionsRequest;
import com.cloudprojecteam.cloud_project_api.controller.SpaceCreateRequest.LocationRequest;
import com.cloudprojecteam.cloud_project_api.controller.SpaceCreateRequest.PhotoRefRequest;
import com.cloudprojecteam.cloud_project_api.controller.SpaceCreateRequest.PhotosRequest;
import com.cloudprojecteam.cloud_project_api.controller.SpaceCreateRequest.RulesRequest;
import com.cloudprojecteam.cloud_project_api.domain.Admin;
import com.cloudprojecteam.cloud_project_api.domain.MinuteOfDay;
import com.cloudprojecteam.cloud_project_api.domain.SpaceFacilities;
import com.cloudprojecteam.cloud_project_api.domain.SpaceImpressions;
import com.cloudprojecteam.cloud_project_api.domain.SpaceLocation;
import com.cloudprojecteam.cloud_project_api.domain.SpacePhotoRefs;
import com.cloudprojecteam.cloud_project_api.domain.SpaceRules;
import com.cloudprojecteam.cloud_project_api.service.AdminSpaceDetailView;
import com.cloudprojecteam.cloud_project_api.service.SpaceSectionService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 공간 정보를 섹션 단위로 수정하고 공개 상태를 전환합니다.
 *
 * <p>요청 본문은 공간 등록 요청의 섹션 모델을 그대로 사용합니다. API 명세에서 섹션 수정 요청과 공간 등록 요청의 섹션
 * 스키마를 같게 정의했기 때문입니다.
 *
 * <p>수정자는 요청 본문에 포함하지 않고 공통 인증 필터가 확인한 관리자를 사용합니다. 수정에 성공하면 변경 사항이
 * 반영된 공간 전체 정보를 반환합니다.
 */
@RestController
public class AdminSpaceSectionController {

	private static final String SPACE_PATH = "/api/admin/spaces/{spaceId}";

	private final SpaceSectionService spaceSectionService;

	private final PhotoUrlFactory photoUrlFactory;

	AdminSpaceSectionController(SpaceSectionService spaceSectionService, PhotoUrlFactory photoUrlFactory) {
		this.spaceSectionService = spaceSectionService;
		this.photoUrlFactory = photoUrlFactory;
	}

	@PutMapping(SPACE_PATH + "/location")
	AdminSpace updateLocation(@PathVariable UUID spaceId, @Valid @RequestBody LocationRequest request, Admin admin) {
		SpaceLocation location = new SpaceLocation(request.name(), request.floor(), request.locationDetail(),
				request.purposes());
		return respond(this.spaceSectionService.updateLocation(spaceId, request.buildingId(), location, admin));
	}

	@PutMapping(SPACE_PATH + "/photos")
	AdminSpace updatePhotos(@PathVariable UUID spaceId, @Valid @RequestBody PhotosRequest request, Admin admin) {
		SpacePhotoRefs photos = new SpacePhotoRefs(request.entrance().id(), request.approach().id(),
				request.inside().id(), request.extras().stream().map(PhotoRefRequest::id).toList());
		return respond(this.spaceSectionService.updatePhotos(spaceId, photos, admin));
	}

	@PutMapping(SPACE_PATH + "/rules")
	AdminSpace updateRules(@PathVariable UUID spaceId, @Valid @RequestBody RulesRequest request, Admin admin) {
		SpaceRules rules = new SpaceRules(request.isCafe(), request.talkAllowed(),
				MinuteOfDay.parse(request.hours().open()), MinuteOfDay.parse(request.hours().close()),
				request.noiseLevel());
		return respond(this.spaceSectionService.updateRules(spaceId, rules, admin));
	}

	@PutMapping(SPACE_PATH + "/facilities")
	AdminSpace updateFacilities(@PathVariable UUID spaceId, @Valid @RequestBody FacilitiesRequest request,
			Admin admin) {
		SpaceFacilities facilities = new SpaceFacilities(request.tableCount(), request.maxSeatsPerTable(),
				request.chargeableTables(), request.freeWifi());
		return respond(this.spaceSectionService.updateFacilities(spaceId, facilities, admin));
	}

	@PutMapping(SPACE_PATH + "/impressions")
	AdminSpace updateImpressions(@PathVariable UUID spaceId, @Valid @RequestBody ImpressionsRequest request,
			Admin admin) {
		SpaceImpressions impressions = new SpaceImpressions(request.pros(), request.cons(), request.note());
		return respond(this.spaceSectionService.updateImpressions(spaceId, impressions, admin));
	}

	/**
	 * 공개 여부를 전환합니다. 비공개로 전환한 공간은 다음 요청부터 사용자 API의 조회 대상에서 제외됩니다.
	 */
	@PutMapping(SPACE_PATH + "/visibility")
	AdminSpace setVisibility(@PathVariable UUID spaceId, @Valid @RequestBody VisibilityRequest request,
			Admin admin) {
		return respond(this.spaceSectionService.updateVisibility(spaceId, request.isPublic(), admin));
	}

	private AdminSpace respond(AdminSpaceDetailView view) {
		return AdminSpace.of(view, this.photoUrlFactory);
	}

}
