package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.ReinspectionRequest;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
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
	 * 현재 기기가 공간에 접수한 처리 대기 중인 요청을 항목과 함께 쓰기 잠금으로 조회합니다. 응답을 만들 때 트랜잭션
	 * 밖에서 항목을 지연 로딩하지 않도록 함께 가져옵니다.
	 *
	 * <p>관리자가 같은 요청을 처리하는 중에 사용자가 요청을 다시 저장하면, 사용자 저장은 처리가 끝날 때까지 기다립니다.
	 * 처리가 끝난 요청은 더 이상 대기 상태가 아니므로 조회되지 않고 새 요청으로 접수됩니다. 잠금이 없으면 사용자
	 * 저장이 처리 결과 연결을 지우고 이미 공개된 처리 결과의 항목을 바꿀 수 있습니다.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select request from ReinspectionRequest request
			left join fetch request.categories
			where request.spaceId = :spaceId and request.deviceId = :deviceId and request.resultId is null
			""")
	Optional<ReinspectionRequest> findPendingWithCategories(@Param("spaceId") UUID spaceId,
			@Param("deviceId") UUID deviceId);

	/**
	 * 공간의 처리 대기 중인 요청을 쓰기 잠금과 함께 조회합니다.
	 *
	 * <p>두 관리자가 같은 공간의 요청을 동시에 처리하면 나중에 실행된 요청은 먼저 실행된 처리가 끝날 때까지 기다립니다.
	 * 먼저 실행된 처리가 완료되면 해당 요청은 더 이상 처리 대기 상태가 아니므로 조회되지 않고, 확인 결과가 중복으로
	 * 생성되지 않습니다.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select request from ReinspectionRequest request
			where request.spaceId = :spaceId and request.resultId is null
			""")
	List<ReinspectionRequest> findPendingForUpdate(@Param("spaceId") UUID spaceId);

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
