package com.cloudprojecteam.cloud_project_api.controller;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 장소 쿼리 파라미터의 좌표가 위도 -90~90, 경도 -180~180 범위 안에 있는지 검증합니다.
 *
 * <p>API 계약의 장소 형식 정규식은 자릿수만 제한하므로, 범위를 벗어난 좌표는 이 검증으로 거릅니다. 범위를 벗어난
 * 좌표로 거리를 계산하면 의미 없는 값이 응답에 포함되기 때문입니다.
 */
@Target({ ElementType.PARAMETER, ElementType.FIELD })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CoordinatesInRangeValidator.class)
public @interface CoordinatesInRange {

	String message() default "latitude must be between -90 and 90 and longitude between -180 and 180";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}
