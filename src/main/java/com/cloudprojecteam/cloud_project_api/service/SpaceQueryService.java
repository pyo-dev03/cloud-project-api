package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.domain.Photo;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionCategory;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionRequest;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionResult;
import com.cloudprojecteam.cloud_project_api.domain.Review;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.RatingSummaryRow;
import com.cloudprojecteam.cloud_project_api.infrastructure.ReinspectionRequestRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.ReinspectionResultRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.ReviewRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 사용자 화면에 필요한 공간 정보를 조회합니다.
 *
 * <p>비공개 공간은 존재하지 않는 공간과 같은 에러로 처리하여 공간의 존재 여부가 노출되지 않도록 합니다.
 *
 * <p>사진, 별점 집계, 최신 후기, 재조사 결과는 공간 목록 단위로 한 번에 조회합니다. 공간 조회와 공간 검색이 같은
 * 조립 과정을 사용하며, 검색 후보가 많아도 공간 수에 비례해 쿼리 수가 늘어나지 않습니다.
 *
 * <p>재조사 결과의 항목은 결과에 연결된 요청의 항목을 합친 뒤 중복을 제거하고 열거값 정의 순서로 정렬합니다.
 */
@Service
public class SpaceQueryService {

	private static final int RECENT_REVIEW_LIMIT = 3;

	private final SpaceRepository spaceRepository;

	private final PhotoRepository photoRepository;

	private final ReviewRepository reviewRepository;

	private final ReinspectionResultRepository reinspectionResultRepository;

	private final ReinspectionRequestRepository reinspectionRequestRepository;

	SpaceQueryService(SpaceRepository spaceRepository, PhotoRepository photoRepository,
			ReviewRepository reviewRepository, ReinspectionResultRepository reinspectionResultRepository,
			ReinspectionRequestRepository reinspectionRequestRepository) {
		this.spaceRepository = spaceRepository;
		this.photoRepository = photoRepository;
		this.reviewRepository = reviewRepository;
		this.reinspectionResultRepository = reinspectionResultRepository;
		this.reinspectionRequestRepository = reinspectionRequestRepository;
	}

	@Transactional(readOnly = true)
	public SpaceView findPublic(UUID spaceId) {
		Space space = this.spaceRepository.findWithBuildingById(spaceId)
				.filter(Space::isPublic)
				.orElseThrow(() -> new ApiException(ErrorCode.SPACE_NOT_FOUND));
		return toViews(List.of(space)).getFirst();
	}

	/**
	 * 공간 목록에 사용자 피드백을 추가합니다. 반환 목록의 순서는 전달받은 공간 목록의 순서와 같습니다.
	 *
	 * <p>공간의 건물과 이용 목적은 호출부에서 미리 조회해 두어야 합니다. 이 메서드는 호출부의 트랜잭션 안에서
	 * 실행합니다.
	 */
	List<SpaceView> toViews(List<Space> spaces) {
		if (spaces.isEmpty()) {
			return List.of();
		}
		List<UUID> spaceIds = spaces.stream().map(Space::getId).toList();
		Map<UUID, List<Photo>> photos = this.photoRepository.findBySpaceIdInOrderBySortOrderAsc(spaceIds)
				.stream()
				.collect(Collectors.groupingBy(Photo::getSpaceId));
		Map<UUID, RatingSummaryRow> ratings = this.reviewRepository.summarizeBySpaceIds(spaceIds)
				.stream()
				.collect(Collectors.toMap(RatingSummaryRow::spaceId, Function.identity()));
		Map<UUID, List<Review>> reviews = this.reviewRepository.findRecentBySpaceIds(spaceIds, RECENT_REVIEW_LIMIT)
				.stream()
				.collect(Collectors.groupingBy(Review::getSpaceId));
		Map<UUID, List<SpaceView.ResultView>> results = resultViews(spaceIds);
		return spaces.stream().map(space -> {
			RatingSummaryRow rating = ratings.get(space.getId());
			return new SpaceView(space, photos.getOrDefault(space.getId(), List.of()),
					rating != null ? roundToOneDecimal(rating.average()) : null, rating != null ? rating.count() : 0,
					reviews.getOrDefault(space.getId(), List.of()), results.getOrDefault(space.getId(), List.of()));
		}).toList();
	}

	private Map<UUID, List<SpaceView.ResultView>> resultViews(List<UUID> spaceIds) {
		List<ReinspectionResult> results = this.reinspectionResultRepository
				.findBySpaceIdInOrderByResolvedAtDesc(spaceIds);
		if (results.isEmpty()) {
			return Map.of();
		}
		Map<UUID, Set<ReinspectionCategory>> categories = this.reinspectionRequestRepository
				.findWithCategoriesByResultIdIn(results.stream().map(ReinspectionResult::getId).toList())
				.stream()
				.collect(Collectors.groupingBy(ReinspectionRequest::getResultId,
						Collectors.flatMapping(request -> request.getCategories().stream(),
								Collectors.toCollection(() -> EnumSet.noneOf(ReinspectionCategory.class)))));
		return results.stream()
				.collect(Collectors.groupingBy(ReinspectionResult::getSpaceId,
						Collectors.mapping(result -> new SpaceView.ResultView(
								List.copyOf(categories.getOrDefault(result.getId(),
										EnumSet.noneOf(ReinspectionCategory.class))),
								result.getResult(), result.getResolvedAt()), Collectors.toList())));
	}

	private Double roundToOneDecimal(Double value) {
		return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
	}

}
