package com.cloudprojecteam.cloud_project_api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * 사용자가 공간에 남긴 별점과 후기를 나타냅니다.
 *
 * <p>같은 기기는 한 공간에 하루 한 건만 등록할 수 있습니다. 날짜는 한국 표준시를 기준으로 판단하며, 같은 날 다시
 * 등록하면 기존 기록을 교체합니다.
 *
 * <p>기기 식별자는 하루 한 건 제한을 판단하는 데만 사용하며, API 응답에는 포함하지 않습니다.
 */
@Entity
@Table(name = "reviews")
public class Review {

	@Id
	private UUID id;

	@Column(name = "space_id")
	private UUID spaceId;

	@Column(name = "device_id")
	private UUID deviceId;

	@Column(name = "review_date")
	private LocalDate reviewDate;

	private int rating;

	private String comment;

	@Column(name = "created_at")
	private OffsetDateTime createdAt;

	@Column(name = "updated_at")
	private OffsetDateTime updatedAt;

	protected Review() {
	}

	public static Review create(UUID id, UUID spaceId, UUID deviceId, LocalDate reviewDate, int rating,
			String comment, OffsetDateTime createdAt) {
		Review review = new Review();
		review.id = id;
		review.spaceId = spaceId;
		review.deviceId = deviceId;
		review.reviewDate = reviewDate;
		review.rating = rating;
		review.comment = comment;
		review.createdAt = createdAt;
		review.updatedAt = createdAt;
		return review;
	}

	/**
	 * 별점과 후기 내용을 모두 교체합니다. 후기 내용이 빈 값이면 기존 내용을 유지하지 않고 빈 값으로 교체하며, 최초
	 * 등록 시각은 유지합니다.
	 */
	public void replace(int rating, String comment, OffsetDateTime updatedAt) {
		this.rating = rating;
		this.comment = comment;
		this.updatedAt = updatedAt;
	}

	public UUID getSpaceId() {
		return this.spaceId;
	}

	public int getRating() {
		return this.rating;
	}

	public String getComment() {
		return this.comment;
	}

	public OffsetDateTime getCreatedAt() {
		return this.createdAt;
	}

}
