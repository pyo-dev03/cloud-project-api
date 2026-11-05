package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.ReinspectionRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReinspectionRequestRepository extends JpaRepository<ReinspectionRequest, UUID> {

	List<ReinspectionRequest> findBySpaceIdAndResultIdIsNullOrderByCreatedAtDesc(UUID spaceId);

}
