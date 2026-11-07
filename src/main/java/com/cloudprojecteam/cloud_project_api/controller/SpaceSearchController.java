package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.domain.PlaceQuery;
import com.cloudprojecteam.cloud_project_api.domain.Purpose;
import com.cloudprojecteam.cloud_project_api.domain.Requirement;
import com.cloudprojecteam.cloud_project_api.domain.SearchCondition;
import com.cloudprojecteam.cloud_project_api.domain.SortKey;
import com.cloudprojecteam.cloud_project_api.service.SpaceSearchResult;
import com.cloudprojecteam.cloud_project_api.service.SpaceSearchService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.hibernate.validator.constraints.Range;
import org.hibernate.validator.constraints.UniqueElements;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 공간 검색 요청을 처리합니다.
 *
 * <p>필수 파라미터도 프레임워크의 필수 지정 대신 검증 애너테이션으로 확인합니다. 누락된 파라미터를 다른 입력값
 * 오류와 같은 형식의 실패 필드 목록으로 반환하기 위한 처리입니다.
 *
 * <p>필요 조건과 정렬 기준은 쉼표로 구분한 목록으로 받습니다. 집합으로 받으면 중복이 조용히 합쳐지므로 목록으로
 * 받아 중복을 검증합니다.
 *
 * <p>정렬 기준을 생략하면 거리 기준만 적용하고, 검색 기준 시각을 생략하면 초 단위로 절삭한 서버 현재 시각을
 * 적용합니다. 실제 적용한 기준 시각은 응답과 대안의 재검색 쿼리에 포함합니다.
 */
@RestController
public class SpaceSearchController {

	private static final String DUPLICATES_MESSAGE = "must not contain duplicates";

	private final SpaceSearchService spaceSearchService;

	private final PhotoUrlFactory photoUrlFactory;

	SpaceSearchController(SpaceSearchService spaceSearchService, PhotoUrlFactory photoUrlFactory) {
		this.spaceSearchService = spaceSearchService;
		this.photoUrlFactory = photoUrlFactory;
	}

	@GetMapping("/api/spaces/search")
	SpaceSearchResponse searchSpaces(
			@RequestParam(required = false) @NotNull @Pattern(regexp = PlaceQuery.PATTERN,
					message = PlaceQuery.PATTERN_MESSAGE) @CoordinatesInRange String origin,
			@RequestParam(required = false) @NotNull Purpose purpose,
			@RequestParam(required = false) @NotNull @Range(min = 1, max = 10) Integer headcount,
			@RequestParam(required = false) @UniqueElements(message = DUPLICATES_MESSAGE) List<Requirement> require,
			@RequestParam(required = false) @Size(min = 1) @UniqueElements(
					message = DUPLICATES_MESSAGE) List<SortKey> sort,
			@RequestParam(required = false) @DateTimeFormat(
					iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime searchedAt) {
		SearchCondition condition = new SearchCondition(purpose, headcount, require != null ? require : List.of(),
				sort != null ? sort : List.of(SortKey.NEAR));
		OffsetDateTime appliedAt = searchedAt != null ? searchedAt
				: OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS);
		SpaceSearchResult result = this.spaceSearchService.search(PlaceQuery.parse(origin), condition, appliedAt);
		List<SpaceCandidate> candidates = result.candidates()
				.stream()
				.map(candidate -> SpaceCandidate.of(candidate, this.photoUrlFactory))
				.toList();
		List<AlternativeInfo> alternatives = result.alternatives()
				.stream()
				.map(alternative -> AlternativeInfo.of(alternative, origin, appliedAt))
				.toList();
		return new SpaceSearchResponse(result.searchedAt(), candidates.size(), candidates, alternatives);
	}

}
