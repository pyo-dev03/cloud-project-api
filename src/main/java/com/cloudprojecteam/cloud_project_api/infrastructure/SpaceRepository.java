package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.Space;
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
 */
public interface SpaceRepository extends JpaRepository<Space, UUID> {

	@Query("""
			select space from Space space
			join fetch space.building
			left join fetch space.purposes
			where space.id = :spaceId
			""")
	Optional<Space> findWithBuildingById(@Param("spaceId") UUID spaceId);

}
