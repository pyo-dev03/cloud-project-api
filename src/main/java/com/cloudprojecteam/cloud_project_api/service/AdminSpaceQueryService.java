package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.domain.SpaceHistory;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.ReinspectionRequestRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceActivityRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 관리자 화면에 필요한 공간 정보를 조회합니다.
 *
 * <p>상세 조회에서는 공간과 건물, 사진, 작업 이력, 처리 대기 중인 재조사 요청을 각각 조회하여 결과를
 * 조합합니다. 한 공간에 여러 종류의 연관 데이터가 연결되어 있으므로 하나의 쿼리로 모두 조회하지 않습니다.
 */
@Service
public class AdminSpaceQueryService {

	private final SpaceRepository spaceRepository;

	private final PhotoRepository photoRepository;

	private final SpaceActivityRepository spaceActivityRepository;

	private final ReinspectionRequestRepository reinspectionRequestRepository;

	AdminSpaceQueryService(SpaceRepository spaceRepository, PhotoRepository photoRepository,
			SpaceActivityRepository spaceActivityRepository,
			ReinspectionRequestRepository reinspectionRequestRepository) {
		this.spaceRepository = spaceRepository;
		this.photoRepository = photoRepository;
		this.spaceActivityRepository = spaceActivityRepository;
		this.reinspectionRequestRepository = reinspectionRequestRepository;
	}

	@Transactional(readOnly = true)
	public AdminSpaceDetailView findDetail(UUID spaceId) {
		Space space = this.spaceRepository.findWithBuildingById(spaceId)
				.orElseThrow(() -> new ApiException(ErrorCode.SPACE_NOT_FOUND));
		return toDetailView(space);
	}

	AdminSpaceDetailView toDetailView(Space space) {
		SpaceHistory history = SpaceHistory.from(this.spaceActivityRepository.findBySpaceId(space.getId()));
		return new AdminSpaceDetailView(space, this.photoRepository.findBySpaceId(space.getId()), history,
				this.reinspectionRequestRepository
						.findBySpaceIdAndResultIdIsNullOrderByCreatedAtDesc(space.getId()));
	}


}
