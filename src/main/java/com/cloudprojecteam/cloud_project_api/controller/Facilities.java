package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Space;

public record Facilities(int tableCount, int maxSeatsPerTable, int chargeableTables, boolean freeWifi) {

	public static Facilities from(Space space) {
		return new Facilities(space.facilities().tableCount(), space.facilities().maxSeatsPerTable(),
				space.facilities().chargeableTables(), space.facilities().freeWifi());
	}

}
