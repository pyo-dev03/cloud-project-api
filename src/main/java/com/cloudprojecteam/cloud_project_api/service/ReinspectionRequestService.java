package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.common.UuidV7;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionCategory;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionRequest;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.infrastructure.ReinspectionRequestRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceRepository;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 현재 기기의 재조사 요청을 저장합니다.
 *
 * <p>같은 기기가 같은 공간에 처리 대기 중인 요청을 이미 접수했다면 새 요청을 만들지 않고 기존 요청을 교체합니다.
 * 반복 접수로 처리 대기 건수가 늘어나지 않도록 하기 위한 규칙입니다. 관리자가 요청을 처리한 뒤에는 처리 대기 중인
 * 요청이 없으므로 새 요청으로 접수합니다.
 */
@Service
public class ReinspectionRequestService {

	private final ReinspectionRequestRepository reinspectionRequestRepository;

	private final SpaceRepository spaceRepository;

	private final AnonymousWriteLimiter anonymousWriteLimiter;

	ReinspectionRequestService(ReinspectionRequestRepository reinspectionRequestRepository,
			SpaceRepository spaceRepository, AnonymousWriteLimiter anonymousWriteLimiter) {
		this.reinspectionRequestRepository = reinspectionRequestRepository;
		this.spaceRepository = spaceRepository;
		this.anonymousWriteLimiter = anonymousWriteLimiter;
	}

	@Transactional
	public SavedRequest save(UUID spaceId, UUID deviceId, String clientIp, Set<ReinspectionCategory> categories,
			String detail) {
		this.anonymousWriteLimiter.acquire(deviceId, clientIp);
		this.spaceRepository.findById(spaceId)
				.filter(Space::isPublic)
				.orElseThrow(() -> new ApiException(ErrorCode.SPACE_NOT_FOUND));
		OffsetDateTime now = OffsetDateTime.now().truncatedTo(ChronoUnit.MICROS);
		Optional<ReinspectionRequest> pending = this.reinspectionRequestRepository
				.findPendingWithCategories(spaceId, deviceId);
		if (pending.isPresent()) {
			pending.get().replace(categories, detail, now);
			return new SavedRequest(pending.get(), false);
		}
		ReinspectionRequest request = ReinspectionRequest.create(UuidV7.generate(), spaceId, deviceId, categories,
				detail, now);
		return new SavedRequest(this.reinspectionRequestRepository.save(request), true);
	}

	public record SavedRequest(ReinspectionRequest request, boolean created) {
	}

}
