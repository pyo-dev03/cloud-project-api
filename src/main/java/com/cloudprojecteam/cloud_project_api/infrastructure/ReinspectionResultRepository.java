package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.ReinspectionResult;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReinspectionResultRepository extends JpaRepository<ReinspectionResult, UUID> {

	List<ReinspectionResult> findBySpaceIdInOrderByResolvedAtDesc(Collection<UUID> spaceIds);

}
