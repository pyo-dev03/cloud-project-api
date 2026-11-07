package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.ReinspectionRequest;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReinspectionRequestRepository extends JpaRepository<ReinspectionRequest, UUID> {

	/**
	 * 공간의 처리 대기 중인 요청을 항목과 함께 최근 접수 순으로 조회합니다. 관리자 응답을 만들 때 트랜잭션 밖에서
	 * 항목을 지연 로딩하지 않도록 함께 가져옵니다.
	 */
	@Query("""
			select distinct request from ReinspectionRequest request
			left join fetch request.categories
			where request.spaceId = :spaceId and request.resultId is null
			order by request.createdAt desc
			""")
	List<ReinspectionRequest> findBySpaceIdAndResultIdIsNullOrderByCreatedAtDesc(@Param("spaceId") UUID spaceId);

	/**
	 * 현재 기기가 공간에 접수한 처리 대기 중인 요청을 항목과 함께 조회합니다. 응답을 만들 때 트랜잭션 밖에서 항목을
	 * 지연 로딩하지 않도록 함께 가져옵니다.
	 */
	@Query("""
			select request from ReinspectionRequest request
			left join fetch request.categories
			where request.spaceId = :spaceId and request.deviceId = :deviceId and request.resultId is null
			""")
	Optional<ReinspectionRequest> findPendingWithCategories(@Param("spaceId") UUID spaceId,
			@Param("deviceId") UUID deviceId);

	/**
	 * 처리 결과에 연결된 재조사 요청을 항목과 함께 조회합니다. 결과마다 항목을 따로 조회하지 않도록 한 번의
	 * 쿼리로 가져옵니다.
	 */
	@Query("""
			select distinct request from ReinspectionRequest request
			left join fetch request.categories
			where request.resultId in :resultIds
			""")
	List<ReinspectionRequest> findWithCategoriesByResultIdIn(@Param("resultIds") Collection<UUID> resultIds);

}
