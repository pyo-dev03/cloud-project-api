package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiErrorResponse.InvalidField;
import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ConcurrencyLimiter;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.common.UuidV7;
import com.cloudprojecteam.cloud_project_api.config.PhotoProperties;
import com.cloudprojecteam.cloud_project_api.domain.Photo;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoRepository;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoStorage;
import java.io.IOException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 사진 한 장을 검증하고 WebP로 변환하여 저장합니다.
 *
 * <p>먼저 파일 형식을 확인한 후 동시 변환 실행 권한을 확보하고 이미지를 변환합니다. 지정된 대기 시간 안에 실행
 * 권한을 확보하지 못하면 요청 제한 응답을 반환하여 클라이언트가 해당 사진만 다시 시도할 수 있도록 합니다.
 *
 * <p>사진 기록을 먼저 데이터베이스에 저장한 뒤 객체 저장소에 업로드합니다.
 *
 * <p>객체를 먼저 업로드하면 이후 데이터베이스 저장에 실패했을 때 어떤 기록에서도 참조하지 않는 파일이 남을 수
 * 있습니다.
 *
 * <p>반대로 현재 순서에서 업로드에 실패하면 사진 기록은 남지만 식별자가 클라이언트에 반환되지 않아 공간에
 * 연결할 수 없습니다. 해당 기록은 삭제 예정 시각이 지난 후 정리 작업에서 제거합니다.
 */
@Service
public class PhotoUploadService {

	static final String PROCESSING_LIMITER_KEY = "photo-processing";

	private static final Duration UNATTACHED_RETENTION = Duration.ofHours(24);

	private static final Set<String> SUPPORTED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

	private final PhotoImageConverter photoImageConverter;

	private final PhotoRepository photoRepository;

	private final PhotoStorage photoStorage;

	private final PhotoUrlFactory photoUrlFactory;

	private final ConcurrencyLimiter concurrencyLimiter;

	private final PhotoProperties photoProperties;

	PhotoUploadService(PhotoImageConverter photoImageConverter, PhotoRepository photoRepository,
			PhotoStorage photoStorage, PhotoUrlFactory photoUrlFactory, ConcurrencyLimiter concurrencyLimiter,
			PhotoProperties photoProperties) {
		this.photoImageConverter = photoImageConverter;
		this.photoRepository = photoRepository;
		this.photoStorage = photoStorage;
		this.photoUrlFactory = photoUrlFactory;
		this.concurrencyLimiter = concurrencyLimiter;
		this.photoProperties = photoProperties;
	}

	public Photo upload(MultipartFile file) {
		byte[] converted = convert(file);
		UUID photoId = UuidV7.generate();
		String objectKey = this.photoUrlFactory.objectKey(photoId);
		OffsetDateTime uploadedAt = OffsetDateTime.now();
		Photo photo = this.photoRepository
				.save(Photo.uploaded(photoId, objectKey, uploadedAt, uploadedAt.plus(UNATTACHED_RETENTION)));
		try {
			this.photoStorage.upload(objectKey, converted);
		}
		catch (RuntimeException exception) {
			throw new ApiException(ErrorCode.COMMON_SERVICE_UNAVAILABLE);
		}
		return photo;
	}

	private byte[] convert(MultipartFile file) {
		if (!SUPPORTED_CONTENT_TYPES.contains(file.getContentType())) {
			throw new ApiException(ErrorCode.COMMON_VALIDATION_FAILED, List.of(new InvalidField(
					PhotoImageConverter.FILE_FIELD, "must be image/jpeg, image/png or image/webp")));
		}
		Duration queueTimeout = this.photoProperties.queueTimeout();
		if (!this.concurrencyLimiter.tryAcquire(PROCESSING_LIMITER_KEY,
				this.photoProperties.maxConcurrentProcessing(), queueTimeout)) {
			throw new ApiException(ErrorCode.COMMON_RATE_LIMITED, queueTimeout);
		}
		try {
			return this.photoImageConverter.toWebp(file.getBytes());
		}
		catch (IOException exception) {
			throw new ApiException(ErrorCode.COMMON_VALIDATION_FAILED,
					List.of(new InvalidField(PhotoImageConverter.FILE_FIELD, "must be a decodable image")));
		}
		finally {
			this.concurrencyLimiter.release(PROCESSING_LIMITER_KEY);
		}
	}

	public String publicUrl(Photo photo) {
		return this.photoUrlFactory.publicUrl(photo.getObjectKey());
	}

}
