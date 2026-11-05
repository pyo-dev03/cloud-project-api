package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Photo;
import com.cloudprojecteam.cloud_project_api.service.PhotoUploadService;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 사진 한 장을 업로드합니다. 여러 사진을 업로드할 때도 요청마다 한 장씩 전송합니다.
 *
 * <p>생성된 사진의 공개 URL을 응답 헤더에 포함합니다. 해당 URL에 별도의 API 조회 처리기를 구현하지 않는 것은
 * 명세에 따른 결정입니다.
 *
 * <p>클라이언트는 응답 본문에 포함된 사진 식별자를 이후 공간 등록 요청에 사용합니다.
 */
@RestController
public class AdminPhotoController {

	private static final String PHOTO_PATH = "/api/admin/photos";

	private final PhotoUploadService photoUploadService;

	AdminPhotoController(PhotoUploadService photoUploadService) {
		this.photoUploadService = photoUploadService;
	}

	@PostMapping(path = PHOTO_PATH, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	ResponseEntity<UploadedPhotoResponse> uploadPhoto(@RequestPart("file") MultipartFile file) {
		Photo photo = this.photoUploadService.upload(file);
		return ResponseEntity.created(URI.create(PHOTO_PATH + "/" + photo.getId()))
				.body(UploadedPhotoResponse.of(photo, this.photoUploadService.publicUrl(photo)));
	}

}
