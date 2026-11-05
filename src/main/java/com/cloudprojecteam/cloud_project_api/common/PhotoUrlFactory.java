package com.cloudprojecteam.cloud_project_api.common;

import com.cloudprojecteam.cloud_project_api.config.PhotoProperties;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

/**
 * 사진 식별자를 기준으로 객체 저장소의 객체 이름과 공개 조회 URL을 생성합니다. 두 값의 생성 규칙을 한곳에서
 * 관리합니다.
 *
 * <p>객체 이름에는 사진 식별자를 사용하며 기존 객체를 덮어쓰지 않습니다. 사진을 교체할 때마다 새로운 객체
 * 이름을 사용하므로 기존 콘텐츠 전송 캐시를 무효화할 필요가 없습니다.
 *
 * <p>공개 URL은 콘텐츠 전송 도메인과 객체 이름을 조합하여 생성합니다. 객체 저장소는 비공개로 유지하고 사진
 * 조회는 콘텐츠 전송 경로를 통해서만 허용합니다.
 */
@Component
public class PhotoUrlFactory {

	private static final String OBJECT_KEY_PREFIX = "photos/";

	private static final String OBJECT_KEY_SUFFIX = ".webp";

	private final String cdnDomain;

	PhotoUrlFactory(PhotoProperties photoProperties) {
		Assert.hasText(photoProperties.cdnDomain(), "photo.cdn-domain must be configured");
		this.cdnDomain = photoProperties.cdnDomain();
	}

	public String objectKey(UUID photoId) {
		return OBJECT_KEY_PREFIX + photoId + OBJECT_KEY_SUFFIX;
	}

	public String publicUrl(String objectKey) {
		return "https://" + this.cdnDomain + "/" + objectKey;
	}

}
