package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.SpaceActivity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpaceActivityRepository extends JpaRepository<SpaceActivity, UUID> {

	List<SpaceActivity> findBySpaceId(UUID spaceId);

}
