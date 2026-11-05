package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.config.PhotoProperties;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/**
 * 사진 파일을 객체 저장소에 업로드하고 삭제합니다.
 *
 * <p>업로드할 때 변환된 파일의 콘텐츠 타입과 캐시 정책을 함께 설정합니다. 객체 이름을 덮어쓰지 않으므로 공개
 * 조회 경로에 장기 캐시를 적용할 수 있습니다.
 *
 * <p>삭제할 때는 여러 객체를 하나의 요청으로 처리합니다. 존재하지 않는 객체도 삭제된 것으로 취급하므로 같은
 * 삭제 요청을 반복해도 결과가 달라지지 않습니다.
 */
@Component
public class S3PhotoStorage implements PhotoStorage {

	private static final String CONTENT_TYPE = "image/webp";

	private static final String CACHE_CONTROL = "public, max-age=31536000, immutable";

	private final S3Client s3Client;

	private final String bucket;

	S3PhotoStorage(S3Client s3Client, PhotoProperties photoProperties) {
		Assert.hasText(photoProperties.bucket(), "photo.bucket must be configured");
		this.s3Client = s3Client;
		this.bucket = photoProperties.bucket();
	}

	@Override
	public void upload(String objectKey, byte[] content) {
		PutObjectRequest request = PutObjectRequest.builder()
				.bucket(this.bucket)
				.key(objectKey)
				.contentType(CONTENT_TYPE)
				.cacheControl(CACHE_CONTROL)
				.build();
		this.s3Client.putObject(request, RequestBody.fromBytes(content));
	}

	@Override
	public void deleteAll(List<String> objectKeys) {
		if (objectKeys.isEmpty()) {
			return;
		}
		List<ObjectIdentifier> objects = objectKeys.stream()
				.map(objectKey -> ObjectIdentifier.builder().key(objectKey).build())
				.toList();
		DeleteObjectsRequest request = DeleteObjectsRequest.builder()
				.bucket(this.bucket)
				.delete(Delete.builder().objects(objects).build())
				.build();
		this.s3Client.deleteObjects(request);
	}

}
