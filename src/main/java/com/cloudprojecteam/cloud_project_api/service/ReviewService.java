package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.common.UuidV7;
import com.cloudprojecteam.cloud_project_api.domain.Review;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.infrastructure.ReviewRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceRepository;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 현재 기기에서 오늘 남긴 별점과 후기를 조회하고 저장합니다.
 *
 * <p>같은 기기는 한 공간에 하루 한 건만 등록할 수 있으며, 날짜는 한국 표준시를 기준으로 판단합니다. 오늘 등록한
 * 기록이 있으면 새로 만들지 않고 전체 내용을 교체합니다.
 *
 * <p>저장 시각은 데이터베이스가 저장하는 마이크로초 단위로 자릅니다. 실행 환경에 따라 현재 시각이 나노초 단위로
 * 생성되면 저장 응답과 이후 조회 응답의 시각이 달라지기 때문입니다.
 *
 * <p>별점 집계는 저장하지 않고 조회 시점에 계산하므로 저장 후 별도의 집계 갱신 작업이 필요하지 않습니다.
 */
@Service
public class ReviewService {

	private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

	private final ReviewRepository reviewRepository;

	private final SpaceRepository spaceRepository;

	private final AnonymousWriteLimiter anonymousWriteLimiter;

	ReviewService(ReviewRepository reviewRepository, SpaceRepository spaceRepository,
			AnonymousWriteLimiter anonymousWriteLimiter) {
		this.reviewRepository = reviewRepository;
		this.spaceRepository = spaceRepository;
		this.anonymousWriteLimiter = anonymousWriteLimiter;
	}

	@Transactional(readOnly = true)
	public Optional<Review> findToday(UUID spaceId, UUID deviceId) {
		requirePublicSpace(spaceId);
		return this.reviewRepository.findBySpaceIdAndDeviceIdAndReviewDate(spaceId, deviceId, LocalDate.now(KOREA));
	}

	@Transactional
	public SavedReview save(UUID spaceId, UUID deviceId, String clientIp, int rating, String comment) {
		this.anonymousWriteLimiter.acquire(deviceId, clientIp);
		requirePublicSpace(spaceId);
		OffsetDateTime now = OffsetDateTime.now().truncatedTo(ChronoUnit.MICROS);
		LocalDate today = now.atZoneSameInstant(KOREA).toLocalDate();
		Optional<Review> existing = this.reviewRepository.findBySpaceIdAndDeviceIdAndReviewDate(spaceId, deviceId,
				today);
		if (existing.isPresent()) {
			existing.get().replace(rating, comment, now);
			return new SavedReview(existing.get(), false);
		}
		Review review = Review.create(UuidV7.generate(), spaceId, deviceId, today, rating, comment, now);
		return new SavedReview(this.reviewRepository.save(review), true);
	}

	private void requirePublicSpace(UUID spaceId) {
		this.spaceRepository.findById(spaceId)
				.filter(Space::isPublic)
				.orElseThrow(() -> new ApiException(ErrorCode.SPACE_NOT_FOUND));
	}

	public record SavedReview(Review review, boolean created) {
	}

}
