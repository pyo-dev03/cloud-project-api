package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Photo;
import java.util.UUID;

public record PhotoInfo(UUID id, String url) {

	public static PhotoInfo of(Photo photo, String url) {
		return new PhotoInfo(photo.getId(), url);
	}

}
