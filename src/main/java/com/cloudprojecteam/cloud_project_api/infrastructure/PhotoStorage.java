package com.cloudprojecteam.cloud_project_api.infrastructure;

import java.util.List;

/**
 * 사진 파일을 외부 저장소에 업로드하고 삭제하는 기능을 정의합니다.
 *
 * <p>외부 저장소를 호출하는 구성 요소이므로 인터페이스와 구현을 분리합니다. 테스트에서는 실제 외부 호출을
 * 수행하지 않도록 대체 구현을 사용합니다.
 */
public interface PhotoStorage {

	void upload(String objectKey, byte[] content);

	void deleteAll(List<String> objectKeys);

}
