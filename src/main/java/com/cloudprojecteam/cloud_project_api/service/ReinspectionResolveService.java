package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.common.UuidV7;
import com.cloudprojecteam.cloud_project_api.domain.Admin;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionRequest;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionResult;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.domain.SpaceActivity;
import com.cloudprojecteam.cloud_project_api.infrastructure.ReinspectionRequestRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.ReinspectionResultRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceActivityRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceRepository;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 공간의 처리 대기 중인 재조사 요청을 일괄 처리하고, 사용자에게 공개할 확인 결과를 하나 생성합니다.
 *
 * <p>처리 대상은 호출 시점에 처리 대기 중인 요청으로 한정합니다. 처리 대기 중인 요청이 없으면 확인 결과를 만들지
 * 않고 충돌 응답을 반환합니다. 다른 관리자가 먼저 처리한 경우가 해당합니다.
 *
 * <p>요청 완료 처리, 확인 결과 생성, 비공개 전환을 하나의 트랜잭션에서 수행합니다. 재조사 처리 이력은 최근 수정
 * 정보에 반영하고, 비공개 전환 이력은 공개 상태 전환 API와 같은 형식으로 따로 기록합니다.
 *
 * <p>확인 결과의 항목은 저장하지 않고 연결된 요청의 항목에서 계산하므로, 요청을 결과에 연결하는 것으로 충분합니다.
 * 요청자의 식별 정보는 확인 결과와 작업 이력에 기록하지 않습니다.
 */
@Service
public class ReinspectionResolveService {

	private final SpaceRepository spaceRepository;

	private final ReinspectionRequestRepository reinspectionRequestRepository;

	private final ReinspectionResultRepository reinspectionResultRepository;

	private final SpaceActivityRepository spaceActivityRepository;

	private final AdminSpaceQueryService adminSpaceQueryService;

	ReinspectionResolveService(SpaceRepository spaceRepository,
			ReinspectionRequestRepository reinspectionRequestRepository,
			ReinspectionResultRepository reinspectionResultRepository, SpaceActivityRepository spaceActivityRepository,
			AdminSpaceQueryService adminSpaceQueryService) {
		this.spaceRepository = spaceRepository;
		this.reinspectionRequestRepository = reinspectionRequestRepository;
		this.reinspectionResultRepository = reinspectionResultRepository;
		this.spaceActivityRepository = spaceActivityRepository;
		this.adminSpaceQueryService = adminSpaceQueryService;
	}

	@Transactional
	public AdminSpaceDetailView resolve(UUID spaceId, String result, boolean makePrivate, Admin admin) {
		Space space = this.spaceRepository.findWithBuildingById(spaceId)
				.orElseThrow(() -> new ApiException(ErrorCode.SPACE_NOT_FOUND));
		List<ReinspectionRequest> pending = this.reinspectionRequestRepository.findPendingForUpdate(spaceId);
		if (pending.isEmpty()) {
			throw new ApiException(ErrorCode.REINSPECTION_NOTHING_PENDING);
		}
		OffsetDateTime now = OffsetDateTime.now().truncatedTo(ChronoUnit.MICROS);
		ReinspectionResult reinspectionResult = this.reinspectionResultRepository
				.save(ReinspectionResult.create(UuidV7.generate(), spaceId, result, now));
		pending.forEach(request -> request.resolve(reinspectionResult.getId(), now));
		this.spaceActivityRepository
				.save(SpaceActivity.reinspectionResolve(UuidV7.generate(), spaceId, admin, now));
		if (makePrivate) {
			space.changeVisibility(false);
			this.spaceActivityRepository.save(SpaceActivity.visibilityChange(UuidV7.generate(), spaceId, admin, now));
		}
		this.spaceActivityRepository.flush();
		return this.adminSpaceQueryService.toDetailView(space);
	}

}
