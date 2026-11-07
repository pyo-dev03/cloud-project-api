package com.cloudprojecteam.cloud_project_api.controller;

/**
 * 현재 기기에서 오늘 등록한 후기 응답입니다. 조회 응답에서는 등록 내역이 없으면 빈 값을 반환하며, 저장 응답과 같은
 * 구조를 사용합니다.
 */
public record MyReviewResponse(ReviewInfo review) {
}
