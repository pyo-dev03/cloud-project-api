package com.cloudprojecteam.cloud_project_api.domain;

public record SpaceRules(boolean cafe, boolean talkAllowed, int openMinuteOfDay, int closeMinuteOfDay,
		NoiseLevel noiseLevel) {
}
