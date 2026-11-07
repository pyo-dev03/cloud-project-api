package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.PlaceQuery;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * {@link CoordinatesInRange} 검증을 수행합니다.
 */
class CoordinatesInRangeValidator implements ConstraintValidator<CoordinatesInRange, String> {

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		return PlaceQuery.hasCoordinatesInRange(value);
	}

}
