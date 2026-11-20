package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.DeviceSession;
import com.cloudprojecteam.cloud_project_api.service.AnonymousWriteLimiter;
import com.cloudprojecteam.cloud_project_api.service.ReinspectionRequestService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.LinkedHashSet;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 현재 기기의 재조사 요청을 저장합니다.
 *
 * <p>새 요청을 접수하면 201, 처리 대기 중인 기존 요청을 교체하면 200을 반환합니다. 요청 경로가 리소스를 가리키므로
 * 생성 응답에도 위치 헤더를 추가하지 않습니다.
 */
@RestController
public class MyReinspectionController {

	private final AnonymousWriteLimiter anonymousWriteLimiter;

	private final ReinspectionRequestService reinspectionRequestService;

	MyReinspectionController(AnonymousWriteLimiter anonymousWriteLimiter,
			ReinspectionRequestService reinspectionRequestService) {
		this.anonymousWriteLimiter = anonymousWriteLimiter;
		this.reinspectionRequestService = reinspectionRequestService;
	}

	@PutMapping("/api/spaces/{spaceId}/my-reinspection")
	ResponseEntity<MyReinspectionResponse> saveMyReinspection(@PathVariable UUID spaceId, DeviceSession session,
			@Valid @RequestBody MyReinspectionRequest request, HttpServletRequest httpRequest) {
		this.anonymousWriteLimiter.acquire(session.deviceId(), httpRequest.getRemoteAddr());
		ReinspectionRequestService.SavedRequest saved = this.reinspectionRequestService.save(spaceId,
				session.deviceId(), new LinkedHashSet<>(request.categories()), request.detail());
		return ResponseEntity.status(saved.created() ? HttpStatus.CREATED : HttpStatus.OK)
				.body(new MyReinspectionResponse(ReinspectionRequestInfo.from(saved.request())));
	}

}
