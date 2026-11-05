package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.Photo;
import com.cloudprojecteam.cloud_project_api.domain.PhotoRole;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PhotoRepository extends JpaRepository<Photo, UUID> {

	/**
	 * 공간에 연결되지 않은 사진만 지정된 공간에 연결합니다.
	 *
	 * <p>사진이 연결되지 않은 상태를 갱신 조건에 포함하여 두 요청이 동일한 사진을 동시에 사용하려 할 때 나중에
	 * 실행된 요청이 기존 연결을 덮어쓰지 못하도록 합니다.
	 *
	 * <p>갱신된 행이 없으면 사진이 존재하지 않거나 이미 다른 공간에 연결된 상태입니다. 호출부에서는 해당 결과를
	 * 검증 실패로 처리합니다.
	 */
	@Modifying
	@Query("""
			update Photo photo
			set photo.spaceId = :spaceId, photo.role = :role, photo.sortOrder = :sortOrder, photo.expiresAt = null
			where photo.id = :photoId and photo.spaceId is null
			""")
	int attachToSpace(@Param("photoId") UUID photoId, @Param("spaceId") UUID spaceId, @Param("role") PhotoRole role,
			@Param("sortOrder") Integer sortOrder);

	List<Photo> findBySpaceId(UUID spaceId);

	List<Photo> findBySpaceIdInOrderBySortOrderAsc(Collection<UUID> spaceIds);

	List<Photo> findBySpaceIdIsNullAndExpiresAtLessThanEqualOrderByExpiresAtAsc(OffsetDateTime expiredBefore,
			Limit limit);

}
