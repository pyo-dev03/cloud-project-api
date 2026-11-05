package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.domain.Photo;
import com.cloudprojecteam.cloud_project_api.domain.PhotoRole;
import java.util.Comparator;
import java.util.List;

/**
 * 공간에 연결된 사진을 역할에 따라 구분하여 담습니다.
 *
 * <p>추가 사진은 데이터베이스에 저장된 표시 순서를 기준으로 정렬합니다.
 */
public record Photos(PhotoInfo entrance, PhotoInfo approach, PhotoInfo inside, List<PhotoInfo> extras) {

	public static Photos of(List<Photo> photos, PhotoUrlFactory photoUrlFactory) {
		return new Photos(required(photos, PhotoRole.ENTRANCE, photoUrlFactory),
				required(photos, PhotoRole.APPROACH, photoUrlFactory),
				required(photos, PhotoRole.INSIDE, photoUrlFactory), extras(photos, photoUrlFactory));
	}

	private static PhotoInfo required(List<Photo> photos, PhotoRole role, PhotoUrlFactory photoUrlFactory) {
		return photos.stream()
				.filter(photo -> photo.getRole() == role)
				.findFirst()
				.map(photo -> PhotoInfo.of(photo, photoUrlFactory.publicUrl(photo.getObjectKey())))
				.orElse(null);
	}

	private static List<PhotoInfo> extras(List<Photo> photos, PhotoUrlFactory photoUrlFactory) {
		return photos.stream()
				.filter(photo -> photo.getRole() == PhotoRole.EXTRA)
				.sorted(Comparator.comparing(Photo::getSortOrder))
				.map(photo -> PhotoInfo.of(photo, photoUrlFactory.publicUrl(photo.getObjectKey())))
				.toList();
	}

}
