package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.domain.Photo;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoStorage;

/**
 * 공간에 연결되지 않은 사진을 삭제 예정 시각이 지난 후 정리합니다.
 *
 * <p>별도의 사진 삭제 API를 제공하지 않으므로 주기 실행 작업에서 삭제를 담당합니다.
 *
 * <p>객체 저장소의 파일을 먼저 삭제한 뒤 데이터베이스 기록을 삭제합니다. 기록을 먼저 삭제하면 객체를 식별할 수
 * 있는 정보가 사라져 이후 정리가 어려워지기 때문입니다. 삭제에 실패하면 기록을 유지하여 다음 실행에서 다시
 * 시도합니다.
 *
 * <p>한 번에 처리하는 사진 수를 제한합니다. 일반 API 요청과 데이터베이스 연결을 공유하므로 정리 작업이 연결을
 * 장시간 점유하지 않도록 하기 위한 조치입니다. 처리하지 못한 사진은 다음 실행에서 정리합니다.
 *
 * <p>여러 인스턴스에서 동시에 실행될 수 있으므로 사진 기록은 단일 삭제 쿼리로 처리합니다. 다른 인스턴스에서 이미 삭제한
 * 기록은 건너뛰며, 객체 저장소에서도 존재하지 않는 객체에 대한 삭제 요청을 성공으로 처리합니다.
 */
@Component
public class UnattachedPhotoCleaner {

	private static final int BATCH_SIZE = 100;

	private final Log log = LogFactory.getLog(getClass());

	private final PhotoRepository photoRepository;

	private final PhotoStorage photoStorage;

	UnattachedPhotoCleaner(PhotoRepository photoRepository, PhotoStorage photoStorage) {
		this.photoRepository = photoRepository;
		this.photoStorage = photoStorage;
	}

	@Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
	public void deleteExpiredPhotos() {
		List<Photo> expired = this.photoRepository
				.findBySpaceIdIsNullAndExpiresAtLessThanEqualOrderByExpiresAtAsc(OffsetDateTime.now(),
						Limit.of(BATCH_SIZE));
		if (expired.isEmpty()) {
			return;
		}
		try {
			this.photoStorage.deleteAll(expired.stream().map(Photo::getObjectKey).toList());
			this.photoRepository.deleteAllByIdInBatch(expired.stream().map(Photo::getId).toList());
			this.log.info("deletedUnattachedPhotos=" + expired.size());
		}
		catch (RuntimeException exception) {
			this.log.warn("unattachedPhotoCleanupFailed photos=" + expired.size(), exception);
		}
	}

}
