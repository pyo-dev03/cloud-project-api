package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.DeviceSession;
import com.cloudprojecteam.cloud_project_api.service.AnonymousWriteLimiter;
import com.cloudprojecteam.cloud_project_api.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 현재 기기에서 오늘 남긴 별점과 후기를 조회하고 저장합니다.
 *
 * <p>기기는 사용자 세션 쿠키로 식별합니다. 쿠키가 없으면 새 세션을 발급하므로 조회 응답은 빈 값이 되고 저장 요청은
 * 새 기록을 만듭니다.
 *
 * <p>새 기록을 만들면 201, 오늘 등록한 기록을 교체하면 200을 반환합니다. 요청 경로가 리소스를 가리키므로 생성
 * 응답에도 위치 헤더를 추가하지 않습니다.
 */
@RestController
public class MyReviewController {

	private static final String PATH = "/api/spaces/{spaceId}/my-review";

	private final AnonymousWriteLimiter anonymousWriteLimiter;

	private final ReviewService reviewService;

	MyReviewController(AnonymousWriteLimiter anonymousWriteLimiter, ReviewService reviewService) {
		this.anonymousWriteLimiter = anonymousWriteLimiter;
		this.reviewService = reviewService;
	}

	@GetMapping(PATH)
	MyReviewResponse getMyReview(@PathVariable UUID spaceId, DeviceSession session) {
		return new MyReviewResponse(
				this.reviewService.findToday(spaceId, session.deviceId()).map(ReviewInfo::from).orElse(null));
	}

	@PutMapping(PATH)
	ResponseEntity<MyReviewResponse> saveMyReview(@PathVariable UUID spaceId, DeviceSession session,
			@Valid @RequestBody ReviewRequest request, HttpServletRequest httpRequest) {
		this.anonymousWriteLimiter.acquire(session.deviceId(), httpRequest.getRemoteAddr());
		ReviewService.SavedReview saved = this.reviewService.save(spaceId, session.deviceId(), request.rating(),
				request.comment());
		return ResponseEntity.status(saved.created() ? HttpStatus.CREATED : HttpStatus.OK)
				.body(new MyReviewResponse(ReviewInfo.from(saved.review())));
	}

}
