package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.Review;
import java.util.Collection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 후기 조회에 필요한 쿼리를 관리합니다.
 *
 * <p>공간 검색은 여러 공간의 후기 정보를 함께 반환하므로, 별점 집계와 최신 후기를 공간 목록 단위로 한 번에
 * 조회합니다. 공간마다 쿼리를 반복하면 후보 수에 비례해 쿼리 수가 늘어나기 때문입니다.
 */
public interface ReviewRepository extends JpaRepository<Review, UUID> {

	Optional<Review> findBySpaceIdAndDeviceIdAndReviewDate(UUID spaceId, UUID deviceId, LocalDate reviewDate);

	@Query("""
			select new com.cloudprojecteam.cloud_project_api.infrastructure.RatingSummaryRow(
				review.spaceId, avg(review.rating), count(review))
			from Review review
			where review.spaceId in :spaceIds
			group by review.spaceId
			""")
	List<RatingSummaryRow> summarizeBySpaceIds(@Param("spaceIds") Collection<UUID> spaceIds);

	/**
	 * 공간별로 최근에 등록한 후기를 지정한 건수만큼 조회합니다.
	 *
	 * <p>공간별 상위 건수를 한 번의 쿼리로 조회하기 위해 윈도 함수를 사용합니다. 등록 시각이 같으면 식별자 역순으로
	 * 정렬하여 결과 순서를 고정합니다.
	 */
	@Query(value = """
			select id, space_id, device_id, review_date, rating, comment, created_at, updated_at
			from (
				select review.*, row_number() over (
					partition by review.space_id order by review.created_at desc, review.id desc) as recent_rank
				from reviews review
				where review.space_id in (:spaceIds)
			) ranked
			where recent_rank <= :limit
			order by space_id, created_at desc, id desc
			""", nativeQuery = true)
	List<Review> findRecentBySpaceIds(@Param("spaceIds") Collection<UUID> spaceIds, @Param("limit") int limit);

}
