package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Review;
import java.time.OffsetDateTime;

/**
 * 사용자에게 공개하는 별점과 후기입니다. 후기를 등록한 기기의 식별자는 포함하지 않습니다.
 */
public record ReviewInfo(int rating, String comment, OffsetDateTime createdAt) {

	public static ReviewInfo from(Review review) {
		return new ReviewInfo(review.getRating(), review.getComment(), review.getCreatedAt());
	}

}
