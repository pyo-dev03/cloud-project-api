package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.GeoPoint;
import java.util.List;

/**
 * 도보 경로 조회 응답입니다. 직선 경로로 대체한 경우 경로에는 출발점과 도착점만 포함합니다.
 */
public record WalkRouteResponse(int distanceM, int walkMin, List<GeoPoint> path, boolean approximate) {
}
