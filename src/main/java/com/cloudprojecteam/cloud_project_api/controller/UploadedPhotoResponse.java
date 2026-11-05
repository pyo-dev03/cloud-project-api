package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Photo;
import java.time.OffsetDateTime;
import java.util.UUID;

public record UploadedPhotoResponse(UUID id, String url, OffsetDateTime expiresAt) {

	public static UploadedPhotoResponse of(Photo photo, String url) {
		return new UploadedPhotoResponse(photo.getId(), url, photo.getExpiresAt());
	}

}
