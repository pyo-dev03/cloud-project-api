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
import com.cloudprojecteam.cloud_project_api.domain.SpaceFacilities;
import com.cloudprojecteam.cloud_project_api.domain.SpaceImpressions;
import com.cloudprojecteam.cloud_project_api.domain.SpaceLocation;
import com.cloudprojecteam.cloud_project_api.domain.SpacePhotoRefs;
import com.cloudprojecteam.cloud_project_api.domain.SpaceRules;
import com.cloudprojecteam.cloud_project_api.domain.SpaceSection;
import com.cloudprojecteam.cloud_project_api.infrastructure.BuildingRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceActivityRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceRepository;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 공간 정보를 섹션 단위로 교체하고 공개 상태를 전환합니다.
 *
 * <p>요청한 섹션만 교체하고 다른 섹션은 변경하지 않습니다. 섹션별 검증 규칙은 공간 등록과 같으며, 다른 데이터를
 * 조회해야 판단할 수 있는 규칙만 서비스에서 검증합니다.
 *
 * <p>수정할 때마다 수정한 섹션과 현재 세션의 관리자를 작업 이력에 기록합니다. 기존 값과 같은 값으로 요청해도
 * 변경 여부를 비교하지 않고 기록합니다.
 *
 * <p>사진 섹션은 기존 사진의 연결을 모두 해제한 뒤 요청한 사진만 다시 연결합니다. 요청에 포함할 수 있는 사진은
 * 연결되지 않은 사진이거나 현재 공간에 연결된 사진이며, 요청에서 제외된 사진은 삭제 예정 시각을 설정하여 사진 정리
 * 작업에서 삭제합니다. 다시 연결하지 못한 사진이 있으면 트랜잭션을 롤백하여 기존 연결을 유지합니다.
 */
@Service
public class SpaceSectionService {

	private final SpaceRepository spaceRepository;

	private final BuildingRepository buildingRepository;

	private final PhotoRepository photoRepository;

	private final SpaceActivityRepository spaceActivityRepository;

	private final AdminSpaceQueryService adminSpaceQueryService;

	SpaceSectionService(SpaceRepository spaceRepository, BuildingRepository buildingRepository,
			PhotoRepository photoRepository, SpaceActivityRepository spaceActivityRepository,
			AdminSpaceQueryService adminSpaceQueryService) {
		this.spaceRepository = spaceRepository;
		this.buildingRepository = buildingRepository;
		this.photoRepository = photoRepository;
		this.spaceActivityRepository = spaceActivityRepository;
		this.adminSpaceQueryService = adminSpaceQueryService;
	}

	@Transactional
	public AdminSpaceDetailView updateLocation(UUID spaceId, UUID buildingId, SpaceLocation location, Admin admin) {
		Space space = findSpace(spaceId);
		Building building = this.buildingRepository.findById(buildingId).orElse(null);
		if (building == null) {
			throw validationFailed(new InvalidField("buildingId", "must be a registered building"));
		}
		if (!building.containsFloor(location.floor())) {
			throw validationFailed(new InvalidField("floor", "must be within the building's floor range and not 0"));
		}
		space.changeLocation(building, location);
		return recorded(space, SpaceSection.LOCATION, admin);
	}

	@Transactional
	public AdminSpaceDetailView updatePhotos(UUID spaceId, SpacePhotoRefs photos, Admin admin) {
		Space space = findSpace(spaceId);
		List<PhotoSlot> slots = slots(photos);
		List<InvalidField> duplicates = duplicates(slots);
		if (!duplicates.isEmpty()) {
			throw new ApiException(ErrorCode.COMMON_VALIDATION_FAILED, duplicates);
		}
		this.photoRepository.detachAllFromSpace(spaceId,
				OffsetDateTime.now().truncatedTo(ChronoUnit.MICROS).plus(PhotoUploadService.UNATTACHED_RETENTION));
		List<InvalidField> failures = new ArrayList<>();
		for (PhotoSlot slot : slots) {
			if (this.photoRepository.attachToSpace(slot.photoId(), spaceId, slot.role(), slot.sortOrder()) == 0) {
				failures.add(new InvalidField(slot.field(), "unknown or already attached photo"));
			}
		}
		if (!failures.isEmpty()) {
			throw new ApiException(ErrorCode.COMMON_VALIDATION_FAILED, List.copyOf(failures));
		}
		return recorded(space, SpaceSection.PHOTOS, admin);
	}

	@Transactional
	public AdminSpaceDetailView updateRules(UUID spaceId, SpaceRules rules, Admin admin) {
		Space space = findSpace(spaceId);
		if (rules.openMinuteOfDay() >= rules.closeMinuteOfDay()) {
			throw validationFailed(new InvalidField("hours.close", "must be later than hours.open"));
		}
		space.changeRules(rules);
		return recorded(space, SpaceSection.RULES, admin);
	}

	@Transactional
	public AdminSpaceDetailView updateFacilities(UUID spaceId, SpaceFacilities facilities, Admin admin) {
		Space space = findSpace(spaceId);
		if (facilities.chargeableTables() > facilities.tableCount()) {
			throw validationFailed(
					new InvalidField("chargeableTables", "must be less than or equal to tableCount"));
		}
		space.changeFacilities(facilities);
		return recorded(space, SpaceSection.FACILITIES, admin);
	}

	@Transactional
	public AdminSpaceDetailView updateImpressions(UUID spaceId, SpaceImpressions impressions, Admin admin) {
		Space space = findSpace(spaceId);
		space.changeImpressions(impressions);
		return recorded(space, SpaceSection.IMPRESSIONS, admin);
	}

	/**
	 * 공개 상태를 요청 값으로 교체합니다. 공개 상태 변경은 섹션 수정과 달리 최근 수정 정보에 반영하지 않고 별도의
	 * 이력으로만 기록합니다.
	 */
	@Transactional
	public AdminSpaceDetailView updateVisibility(UUID spaceId, boolean isPublic, Admin admin) {
		Space space = findSpace(spaceId);
		space.changeVisibility(isPublic);
		this.spaceActivityRepository.saveAndFlush(
				SpaceActivity.visibilityChange(UuidV7.generate(), space.getId(), admin, OffsetDateTime.now().truncatedTo(ChronoUnit.MICROS)));
		return this.adminSpaceQueryService.toDetailView(space);
	}

	private Space findSpace(UUID spaceId) {
		return this.spaceRepository.findWithBuildingById(spaceId)
				.orElseThrow(() -> new ApiException(ErrorCode.SPACE_NOT_FOUND));
	}

	private AdminSpaceDetailView recorded(Space space, SpaceSection section, Admin admin) {
		this.spaceActivityRepository.saveAndFlush(
				SpaceActivity.sectionUpdate(UuidV7.generate(), space.getId(), section, admin, OffsetDateTime.now().truncatedTo(ChronoUnit.MICROS)));
		return this.adminSpaceQueryService.toDetailView(space);
	}

	private ApiException validationFailed(InvalidField field) {
		return new ApiException(ErrorCode.COMMON_VALIDATION_FAILED, List.of(field));
	}

	private List<PhotoSlot> slots(SpacePhotoRefs photos) {
		List<PhotoSlot> slots = new ArrayList<>(List.of(
				new PhotoSlot(photos.entrance(), PhotoRole.ENTRANCE, null, "entrance.id"),
				new PhotoSlot(photos.approach(), PhotoRole.APPROACH, null, "approach.id"),
				new PhotoSlot(photos.inside(), PhotoRole.INSIDE, null, "inside.id")));
		for (int index = 0; index < photos.extras().size(); index++) {
			slots.add(new PhotoSlot(photos.extras().get(index), PhotoRole.EXTRA, index, "extras[" + index + "].id"));
		}
		return slots;
	}

	private List<InvalidField> duplicates(List<PhotoSlot> slots) {
		Set<UUID> seen = new HashSet<>();
		return slots.stream()
				.filter(slot -> !seen.add(slot.photoId()))
				.map(slot -> new InvalidField(slot.field(), "must not reference the same photo more than once"))
				.toList();
	}

	private record PhotoSlot(UUID photoId, PhotoRole role, Integer sortOrder, String field) {
	}

}
