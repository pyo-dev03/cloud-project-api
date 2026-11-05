package com.cloudprojecteam.cloud_project_api.domain;

/**
 * 이용 시간을 자정부터 경과한 분 단위 정수와 시간 표기 문자열 사이에서 변환합니다.
 *
 * <p>시간 타입을 사용하면 24시를 저장하고 조회하는 과정에서 값이 달라질 수 있으므로 분 단위 정수로 저장합니다.
 *
 * <p>API 명세에서는 30분 단위 시간 표기만 허용하며, 입력 형식은 요청 모델에서 검증합니다.
 */
public final class MinuteOfDay {

	private static final int MINUTES_PER_HOUR = 60;

	private MinuteOfDay() {
	}

	public static int parse(String value) {
		String[] parts = value.split(":");
		return Integer.parseInt(parts[0]) * MINUTES_PER_HOUR + Integer.parseInt(parts[1]);
	}

	public static String format(int minuteOfDay) {
		return "%02d:%02d".formatted(minuteOfDay / MINUTES_PER_HOUR, minuteOfDay % MINUTES_PER_HOUR);
	}

}
