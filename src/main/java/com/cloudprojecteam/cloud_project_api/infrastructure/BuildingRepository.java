package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.Building;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BuildingRepository extends JpaRepository<Building, UUID> {

	List<Building> findAllByOrderByNameAsc();

	/**
	 * 공개 공간이 하나 이상 등록된 건물만 이름순으로 조회합니다.
	 *
	 * <p>공개 여부는 저장된 집계 값 없이 조회 시점에 확인합니다. 마지막 공개 공간이 비공개로 전환되면 별도의 갱신
	 * 작업 없이 다음 조회부터 해당 건물이 제외됩니다.
	 */
	@Query("""
			select building from Building building
			where exists (
				select 1 from Space space where space.building = building and space.isPublic = true)
			order by building.name
			""")
	List<Building> findAllWithPublicSpaceOrderByNameAsc();

}
