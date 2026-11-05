package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Building;
import java.util.UUID;

public record BuildingInfo(UUID id, String name, double lat, double lng, FloorRange floorRange) {

	public record FloorRange(int min, int max) {
	}

	public static BuildingInfo from(Building building) {
		return new BuildingInfo(building.getId(), building.getName(), building.getLat(), building.getLng(),
				new FloorRange(building.getFloorMin(), building.getFloorMax()));
	}

}
