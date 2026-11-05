package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.MinuteOfDay;
import com.cloudprojecteam.cloud_project_api.domain.NoiseLevel;
import com.cloudprojecteam.cloud_project_api.domain.Purpose;
import com.cloudprojecteam.cloud_project_api.domain.SpaceFacilities;
import com.cloudprojecteam.cloud_project_api.domain.SpaceImpressions;
import com.cloudprojecteam.cloud_project_api.domain.SpaceLocation;
import com.cloudprojecteam.cloud_project_api.domain.SpacePhotoRefs;
import com.cloudprojecteam.cloud_project_api.domain.SpaceRegistration;
import com.cloudprojecteam.cloud_project_api.domain.SpaceRules;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 공간 등록 요청 모델입니다.
 *
 * <p>필드의 형식, 길이, 개수 제한은 요청 모델에서 검증합니다. 다른 데이터를 조회해야 판단할 수 있는 규칙은
 * 서비스 계층에서 검증합니다.
 *
 * <p>이용 시간은 문자열로 입력받아 분 단위 정수로 변환한 뒤 서비스에 전달합니다.
 */
public record SpaceCreateRequest(@NotBlank @Email String surveyorEmail, @NotNull @Valid LocationRequest location,
		@NotNull @Valid PhotosRequest photos, @NotNull @Valid RulesRequest rules,
		@NotNull @Valid FacilitiesRequest facilities, @NotNull @Valid ImpressionsRequest impressions) {

	private static final String TIME_PATTERN = "^(([01][0-9]|2[0-3]):(00|30)|24:00)$";

	public record LocationRequest(@NotBlank @Size(max = 40) String name, @NotNull UUID buildingId,
			@NotNull Integer floor, @NotBlank @Size(max = 40) String locationDetail,
			@NotEmpty @Size(max = 3) Set<Purpose> purposes) {
	}

	public record PhotoRefRequest(@NotNull UUID id) {
	}

	public record PhotosRequest(@NotNull @Valid PhotoRefRequest entrance, @NotNull @Valid PhotoRefRequest approach,
			@NotNull @Valid PhotoRefRequest inside, @NotNull @Size(max = 7) List<@Valid PhotoRefRequest> extras) {
	}

	public record HoursRequest(@NotNull @Pattern(regexp = TIME_PATTERN) String open,
			@NotNull @Pattern(regexp = TIME_PATTERN) String close) {
	}

	public record RulesRequest(@NotNull Boolean isCafe, @NotNull Boolean talkAllowed,
			@NotNull @Valid HoursRequest hours, @NotNull NoiseLevel noiseLevel) {
	}

	public record FacilitiesRequest(@NotNull @Min(1) Integer tableCount, @NotNull @Min(1) Integer maxSeatsPerTable,
			@NotNull @Min(0) Integer chargeableTables, @NotNull Boolean freeWifi) {
	}

	public record ImpressionsRequest(@NotBlank @Size(max = 40) String pros, @NotBlank @Size(max = 40) String cons,
			@NotBlank @Size(max = 100) String note) {
	}

	public SpaceRegistration toRegistration() {
		return new SpaceRegistration(this.surveyorEmail, this.location.buildingId(),
				new SpaceLocation(this.location.name(), this.location.floor(), this.location.locationDetail(),
						this.location.purposes()),
				new SpacePhotoRefs(this.photos.entrance().id(), this.photos.approach().id(),
						this.photos.inside().id(),
						this.photos.extras().stream().map(PhotoRefRequest::id).toList()),
				new SpaceRules(this.rules.isCafe(), this.rules.talkAllowed(),
						MinuteOfDay.parse(this.rules.hours().open()),
						MinuteOfDay.parse(this.rules.hours().close()), this.rules.noiseLevel()),
				new SpaceFacilities(this.facilities.tableCount(), this.facilities.maxSeatsPerTable(),
						this.facilities.chargeableTables(), this.facilities.freeWifi()),
				new SpaceImpressions(this.impressions.pros(), this.impressions.cons(), this.impressions.note()));
	}

}
