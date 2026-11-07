package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.domain.SpaceActivityType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 공간 조회에 필요한 쿼리를 관리합니다.
 *
 * <p>상세 조회에서는 건물과 이용 목적을 함께 조회합니다. 영속성 컨텍스트를 요청 처리 전체로 확장하지 않으므로
 * 응답 생성 시점에 추가 조회가 발생하지 않도록 필요한 연관 데이터를 미리 가져옵니다.
 *
 * <p>목록 조회에서는 최근 수정 시각과 처리 대기 중인 재조사 요청 건수를 쿼리에서 집계합니다. 공간마다 작업
 * 이력을 모두 조회하면 읽어야 할 행 수가 공간 수에 비례하여 증가하기 때문입니다.
 *
 * <p>상세 조회는 한 공간만 처리하므로 작업 이력을 조회한 뒤 애플리케이션에서 계산합니다.
 */
public interface SpaceRepository extends JpaRepository<Space, UUID> {

	@Query("""
			select space from Space space
			join fetch space.building
			left join fetch space.purposes
			where space.id = :spaceId
			""")
	Optional<Space> findWithBuildingById(@Param("spaceId") UUID spaceId);

	/**
	 * 공개 공간 전체를 건물과 이용 목적과 함께 조회합니다. 공간 검색은 조건 판단과 점수 계산을 애플리케이션에서
	 * 처리하므로 공개 공간을 한 번에 가져옵니다.
	 */
	@Query("""
			select distinct space from Space space
			join fetch space.building
			left join fetch space.purposes
			where space.isPublic = true
			""")
	List<Space> findAllPublicWithBuilding();

	@Query("""
			select new com.cloudprojecteam.cloud_project_api.infrastructure.SpaceListRow(
				space.id, space.name, building.id, building.name, space.isPublic,
				(select max(activity.occurredAt) from SpaceActivity activity
					where activity.spaceId = space.id and activity.type not in :excludedTypes),
				(select count(request) from ReinspectionRequest request
					where request.spaceId = space.id and request.resultId is null))
			from Space space join space.building building
			""")
	List<SpaceListRow> findAllRows(@Param("excludedTypes") Collection<SpaceActivityType> excludedTypes);

}
