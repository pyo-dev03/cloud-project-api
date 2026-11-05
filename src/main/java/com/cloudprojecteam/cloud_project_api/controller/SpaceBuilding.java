package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Building;
import java.util.UUID;

public record SpaceBuilding(UUID id, String name, double lat, double lng) {

	public static SpaceBuilding from(Building building) {
		return new SpaceBuilding(building.getId(), building.getName(), building.getLat(), building.getLng());
	}

}
