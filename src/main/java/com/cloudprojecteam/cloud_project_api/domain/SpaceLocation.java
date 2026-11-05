package com.cloudprojecteam.cloud_project_api.domain;

import java.util.Set;

public record SpaceLocation(String name, int floor, String locationDetail, Set<Purpose> purposes) {
}
