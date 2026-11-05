package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiErrorResponse.InvalidField;
import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.common.UuidV7;
import com.cloudprojecteam.cloud_project_api.domain.Admin;
import com.cloudprojecteam.cloud_project_api.domain.Building;
import com.cloudprojecteam.cloud_project_api.domain.PhotoRole;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.domain.SpaceActivity;
import com.cloudprojecteam.cloud_project_api.domain.SpacePhotoRefs;
import com.cloudprojecteam.cloud_project_api.domain.SpaceRegistration;
import com.cloudprojecteam.cloud_project_api.infrastructure.BuildingRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceActivityRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 공간을 등록하고 최초 조사 기록을 생성합니다.
 *
 * <p>요청 데이터만으로 판단할 수 있는 규칙은 요청 모델에서 검증하고, 다른 데이터를 조회해야 하는 규칙은 서비스
 * 계층에서 검증합니다.
 *
 * <p>서비스에서는 조사자 이메일의 허용 목록 등록 여부, 건물 존재 여부, 층 범위, 충전 가능한 테이블 수와 전체
 * 테이블 수의 관계, 이용 시간의 순서를 검증합니다.
 *
 * <p>검증 실패는 개별적으로 반환하지 않고 모아 한 번에 전달합니다. API 명세에서 여러 필드의 검증 실패를 하나의
 * 응답으로 반환하도록 정의했으며, 조사자가 다섯 단계의 입력 화면을 반복해서 이동하지 않도록 하기 위한
 * 처리입니다.
 *
 * <p>공간을 저장한 후 사진을 연결합니다. 사진 연결에 실패하면 트랜잭션을 롤백하여 공간 등록 결과가 남지 않도록
 * 합니다.
 */
@Service
public class SpaceRegistrationService {

	private final SpaceRepository spaceRepository;

	private final BuildingRepository buildingRepository;

	private final PhotoRepository photoRepository;

	private final SpaceActivityRepository spaceActivityRepository;

	private final AdminDirectory adminDirectory;

	private final AdminSpaceQueryService adminSpaceQueryService;

	SpaceRegistrationService(SpaceRepository spaceRepository, BuildingRepository buildingRepository,
			PhotoRepository photoRepository, SpaceActivityRepository spaceActivityRepository,
			AdminDirectory adminDirectory, AdminSpaceQueryService adminSpaceQueryService) {
		this.spaceRepository = spaceRepository;
		this.buildingRepository = buildingRepository;
		this.photoRepository = photoRepository;
		this.spaceActivityRepository = spaceActivityRepository;
		this.adminDirectory = adminDirectory;
		this.adminSpaceQueryService = adminSpaceQueryService;
	}

	@Transactional
	public AdminSpaceDetailView register(SpaceRegistration registration) {
		List<InvalidField> failures = new ArrayList<>();
		Admin surveyor = this.adminDirectory.findByEmail(registration.surveyorEmail()).orElse(null);
		if (surveyor == null) {
			failures.add(new InvalidField("surveyorEmail", "must be an allowed admin email"));
		}
		Building building = this.buildingRepository.findById(registration.buildingId()).orElse(null);
		if (building == null) {
			failures.add(new InvalidField("location.buildingId", "must be a registered building"));
		}
		else if (!building.containsFloor(registration.location().floor())) {
			failures.add(new InvalidField("location.floor",
					"must be within the building's floor range and not 0"));
		}
		if (registration.facilities().chargeableTables() > registration.facilities().tableCount()) {
			failures.add(new InvalidField("facilities.chargeableTables",
					"must be less than or equal to tableCount"));
		}
		if (registration.rules().openMinuteOfDay() >= registration.rules().closeMinuteOfDay()) {
			failures.add(new InvalidField("rules.hours.close", "must be later than open"));
		}
		failures.addAll(duplicatePhotoFailures(registration.photos()));
		if (!failures.isEmpty()) {
			throw new ApiException(ErrorCode.COMMON_VALIDATION_FAILED, List.copyOf(failures));
		}
		OffsetDateTime registeredAt = OffsetDateTime.now();
		Space space = this.spaceRepository.saveAndFlush(Space.register(UuidV7.generate(), building,
				registration.location(), registration.rules(), registration.facilities(),
				registration.impressions()));
		attachPhotos(space.getId(), registration.photos());
		this.spaceActivityRepository
				.save(SpaceActivity.firstSurvey(UuidV7.generate(), space.getId(), surveyor, registeredAt));
		return this.adminSpaceQueryService.toDetailView(space);
	}

	private List<InvalidField> duplicatePhotoFailures(SpacePhotoRefs photos) {
		List<UUID> ids = photos.all();
		if (ids.size() == Set.copyOf(ids).size()) {
			return List.of();
		}
		return List.of(new InvalidField("photos", "must not reference the same photo more than once"));
	}

	private void attachPhotos(UUID spaceId, SpacePhotoRefs photos) {
		List<InvalidField> failures = new ArrayList<>();
		attach(spaceId, photos.entrance(), PhotoRole.ENTRANCE, null, "photos.entrance.id", failures);
		attach(spaceId, photos.approach(), PhotoRole.APPROACH, null, "photos.approach.id", failures);
		attach(spaceId, photos.inside(), PhotoRole.INSIDE, null, "photos.inside.id", failures);
		for (int index = 0; index < photos.extras().size(); index++) {
			attach(spaceId, photos.extras().get(index), PhotoRole.EXTRA, index,
					"photos.extras[" + index + "].id", failures);
		}
		if (!failures.isEmpty()) {
			throw new ApiException(ErrorCode.COMMON_VALIDATION_FAILED, List.copyOf(failures));
		}
	}

	private void attach(UUID spaceId, UUID photoId, PhotoRole role, Integer sortOrder, String field,
			List<InvalidField> failures) {
		if (this.photoRepository.attachToSpace(photoId, spaceId, role, sortOrder) == 0) {
			failures.add(new InvalidField(field, "unknown or already attached photo"));
		}
	}

}
