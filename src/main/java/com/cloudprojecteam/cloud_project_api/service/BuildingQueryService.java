package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.domain.Building;
import com.cloudprojecteam.cloud_project_api.infrastructure.BuildingRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 관리자용과 사용자용 건물 목록을 조회합니다.
 *
 * <p>관리자용 목록은 공개 공간이 등록되지 않은 건물도 포함해야 하므로 별도의 조회 조건 없이 전체 건물을 반환합니다.
 * 사용자용 목록은 공개 공간이 하나 이상 등록된 건물만 반환합니다. 두 목록은 같은 응답 모델을 사용하고 조회 대상만
 * 다릅니다.
 *
 * <p>정렬은 데이터베이스에서 처리합니다. 건물 이름 컬럼에 한국어 정렬 기준이 지정되어 있으므로 쿼리 결과를
 * 가나다순으로 반환합니다.
 */
@Service
public class BuildingQueryService {

	private final BuildingRepository buildingRepository;

	BuildingQueryService(BuildingRepository buildingRepository) {
		this.buildingRepository = buildingRepository;
	}

	@Transactional(readOnly = true)
	public List<Building> findAll() {
		return this.buildingRepository.findAllByOrderByNameAsc();
	}

	@Transactional(readOnly = true)
	public List<Building> findAllWithPublicSpace() {
		return this.buildingRepository.findAllWithPublicSpaceOrderByNameAsc();
	}

}
