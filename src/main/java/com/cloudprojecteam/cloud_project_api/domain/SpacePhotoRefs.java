package com.cloudprojecteam.cloud_project_api.domain;

import java.util.List;
import java.util.UUID;

public record SpacePhotoRefs(UUID entrance, UUID approach, UUID inside, List<UUID> extras) {

	public List<UUID> all() {
		List<UUID> ids = new java.util.ArrayList<>(List.of(this.entrance, this.approach, this.inside));
		ids.addAll(this.extras);
		return List.copyOf(ids);
	}

}
