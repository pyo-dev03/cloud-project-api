package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Purpose;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import java.util.Set;
import java.util.UUID;

public record Location(String name, UUID buildingId, int floor, String locationDetail, Set<Purpose> purposes) {

	public static Location from(Space space) {
		return new Location(space.location().name(), space.getBuilding().getId(), space.location().floor(),
				space.location().locationDetail(), space.location().purposes());
	}

}
