package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.domain.AlternativeType;
import com.cloudprojecteam.cloud_project_api.domain.GeoPoint;
import com.cloudprojecteam.cloud_project_api.domain.PlaceQuery;
import com.cloudprojecteam.cloud_project_api.domain.Requirement;
import com.cloudprojecteam.cloud_project_api.domain.SearchCondition;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.infrastructure.SpaceRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 검색 조건을 충족하는 공개 공간을 점수순으로 정렬해 반환합니다.
 *
 * <p>공개 공간 전체를 한 번에 조회한 뒤 조건 판단과 점수 계산은 애플리케이션에서 처리합니다. 캠퍼스 규모의 공간
 * 수에서는 데이터베이스에서 조건을 나누어 처리하는 것보다 단순하고, 결과가 없을 때 대안별 후보 수를 계산하면서
 * 같은 공간 데이터를 다시 조회하지 않아도 됩니다.
 *
 * <p>점수가 같으면 거리가 가까운 순서, 거리도 같으면 공간 식별자 문자열 순서로 정렬하여 순위를 고정합니다.
 *
 * <p>검색 결과가 없을 때만 필요 조건 제거, 인원 감소, 필요 조건 전체 제거 순서로 대안을 만들고, 최초 검색과 같은
 * 기준 시각으로 후보 수를 계산합니다. 인원 감소 대안은 요청 인원보다 적은 인원 중 후보가 있는 가장 큰 인원으로
 * 만듭니다. 후보가 없는 대안은 제외하고 후보 수가 많은 순서로 최대 3개를 반환합니다.
 */
@Service
public class SpaceSearchService {

	private static final int MAX_ALTERNATIVES = 3;

	private final SpaceRepository spaceRepository;

	private final PlaceLocator placeLocator;

	private final SpaceQueryService spaceQueryService;

	SpaceSearchService(SpaceRepository spaceRepository, PlaceLocator placeLocator,
			SpaceQueryService spaceQueryService) {
		this.spaceRepository = spaceRepository;
		this.placeLocator = placeLocator;
		this.spaceQueryService = spaceQueryService;
	}

	@Transactional(readOnly = true)
	public SpaceSearchResult search(PlaceQuery origin, SearchCondition condition, OffsetDateTime searchedAt) {
		GeoPoint originPoint = this.placeLocator.locate(origin);
		List<Distanced> spaces = this.spaceRepository.findAllPublicWithBuilding()
				.stream()
				.map(space -> Distanced.of(space, originPoint))
				.toList();
		List<Distanced> matched = filter(spaces, condition, searchedAt).stream()
				.sorted(Comparator
					.comparingDouble((Distanced space) -> -condition.score(space.space(), space.meters()))
					.thenComparingInt(Distanced::meters)
					.thenComparing(space -> space.space().getId().toString()))
				.toList();
		if (matched.isEmpty()) {
			return new SpaceSearchResult(searchedAt, List.of(), alternatives(spaces, condition, searchedAt));
		}
		List<SpaceView> views = this.spaceQueryService.toViews(matched.stream().map(Distanced::space).toList());
		List<SpaceSearchResult.Candidate> candidates = new ArrayList<>();
		for (int index = 0; index < matched.size(); index++) {
			Distanced space = matched.get(index);
			candidates.add(new SpaceSearchResult.Candidate(index + 1, space.meters(), space.walkMinutes(),
					views.get(index)));
		}
		return new SpaceSearchResult(searchedAt, candidates, List.of());
	}

	private List<SpaceSearchResult.Alternative> alternatives(List<Distanced> spaces, SearchCondition condition,
			OffsetDateTime searchedAt) {
		List<SpaceSearchResult.Alternative> alternatives = new ArrayList<>();
		for (Requirement requirement : condition.requirements()) {
			SearchCondition relaxed = condition.withoutRequirement(requirement);
			alternatives.add(new SpaceSearchResult.Alternative(AlternativeType.DROP_REQUIREMENT, requirement, null,
					filter(spaces, relaxed, searchedAt).size(), relaxed));
		}
		for (int headcount = condition.headcount() - 1; headcount >= 1; headcount--) {
			SearchCondition relaxed = condition.withHeadcount(headcount);
			int count = filter(spaces, relaxed, searchedAt).size();
			if (count > 0) {
				alternatives.add(new SpaceSearchResult.Alternative(AlternativeType.DECREASE_HEADCOUNT, null, headcount,
						count, relaxed));
				break;
			}
		}
		if (condition.requirements().size() >= 2) {
			SearchCondition relaxed = condition.withoutRequirements();
			alternatives.add(new SpaceSearchResult.Alternative(AlternativeType.CLEAR_REQUIREMENTS, null, null,
					filter(spaces, relaxed, searchedAt).size(), relaxed));
		}
		return alternatives.stream()
				.filter(alternative -> alternative.count() > 0)
				.sorted(Comparator.comparingInt(SpaceSearchResult.Alternative::count).reversed())
				.limit(MAX_ALTERNATIVES)
				.toList();
	}

	private List<Distanced> filter(List<Distanced> spaces, SearchCondition condition, OffsetDateTime searchedAt) {
		return spaces.stream()
				.filter(space -> condition.matches(space.space(), space.walkMinutes(), searchedAt))
				.toList();
	}

	private record Distanced(Space space, int meters, int walkMinutes) {

		static Distanced of(Space space, GeoPoint origin) {
			GeoPoint building = new GeoPoint(space.getBuilding().getLat(), space.getBuilding().getLng());
			int meters = origin.distanceMetersTo(building);
			return new Distanced(space, meters, GeoPoint.walkMinutes(meters));
		}

	}

}
