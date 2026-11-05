package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.config.SpaceProperties;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.domain.SpaceActivityType;
import com.cloudprojecteam.cloud_project_api.domain.SpaceHistory;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.ReinspectionRequestRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceActivityRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceListRow;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceRepository;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 관리자 화면에 필요한 공간 정보를 조회합니다.
 *
 * <p>상세 조회에서는 공간과 건물, 사진, 작업 이력, 처리 대기 중인 재조사 요청을 각각 조회하여 결과를
 * 조합합니다. 한 공간에 여러 종류의 연관 데이터가 연결되어 있으므로 하나의 쿼리로 모두 조회하지 않습니다.
 *
 * <p>목록 조회에서는 쿼리에서 계산한 집계 결과에 오래됨 여부를 추가합니다. 오래됨 여부는 설정된 기준 일수와
 * 조회 시각을 기준으로 계산하므로 별도로 저장하지 않습니다.
 *
 * <p>목록은 처리 대기 중인 재조사 요청이 있는 공간을 우선 배치하고, 같은 그룹에서는 최근 수정 시각이 오래된
 * 공간부터 정렬합니다.
 */
@Service
public class AdminSpaceQueryService {

	private final SpaceRepository spaceRepository;

	private final PhotoRepository photoRepository;

	private final SpaceActivityRepository spaceActivityRepository;

	private final ReinspectionRequestRepository reinspectionRequestRepository;

	private final SpaceProperties spaceProperties;

	AdminSpaceQueryService(SpaceRepository spaceRepository, PhotoRepository photoRepository,
			SpaceActivityRepository spaceActivityRepository,
			ReinspectionRequestRepository reinspectionRequestRepository, SpaceProperties spaceProperties) {
		this.spaceRepository = spaceRepository;
		this.photoRepository = photoRepository;
		this.spaceActivityRepository = spaceActivityRepository;
		this.reinspectionRequestRepository = reinspectionRequestRepository;
		this.spaceProperties = spaceProperties;
	}

	@Transactional(readOnly = true)
	public AdminSpaceDetailView findDetail(UUID spaceId) {
		Space space = this.spaceRepository.findWithBuildingById(spaceId)
				.orElseThrow(() -> new ApiException(ErrorCode.SPACE_NOT_FOUND));
		return toDetailView(space);
	}

	@Transactional(readOnly = true)
	public List<AdminSpaceSummaryView> findAllSummaries() {
		OffsetDateTime staleBefore = OffsetDateTime.now().minusDays(this.spaceProperties.staleAfterDays());
		return this.spaceRepository.findAllRows(SpaceActivityType.excludedFromLastModified())
				.stream()
				.map(row -> toSummaryView(row, staleBefore))
				.sorted(Comparator.comparing((AdminSpaceSummaryView view) -> view.pendingReinspectionCount() == 0)
						.thenComparing(AdminSpaceSummaryView::lastModifiedAt))
				.toList();
	}

	AdminSpaceDetailView toDetailView(Space space) {
		SpaceHistory history = SpaceHistory.from(this.spaceActivityRepository.findBySpaceId(space.getId()));
		return new AdminSpaceDetailView(space, this.photoRepository.findBySpaceId(space.getId()), history,
				this.reinspectionRequestRepository
						.findBySpaceIdAndResultIdIsNullOrderByCreatedAtDesc(space.getId()));
	}

	private AdminSpaceSummaryView toSummaryView(SpaceListRow row, OffsetDateTime staleBefore) {
		return new AdminSpaceSummaryView(row.id(), row.name(), row.buildingId(), row.buildingName(), row.isPublic(),
				row.lastModifiedAt(), row.lastModifiedAt().isBefore(staleBefore), row.pendingReinspectionCount());
	}

}
