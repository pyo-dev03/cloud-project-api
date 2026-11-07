package com.cloudprojecteam.cloud_project_api.common;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * API 응답에 포함되는 시각을 한국 표준시 기준으로 직렬화합니다.
 *
 * <p>데이터베이스 드라이버는 시간대가 포함된 컬럼을 UTC 기준으로 반환합니다. 따라서 조회한 값을 별도 변환 없이
 * 직렬화하면 명세에서 요구하는 한국 표준시 표기가 보장되지 않습니다.
 *
 * <p>응답 모델마다 시간대 변환을 반복하지 않도록 공통 직렬화 단계에서 일괄 처리합니다.
 *
 * <p>초가 0이어도 초를 생략하지 않도록 형식을 명시합니다. {@link OffsetDateTime#toString()}은 초가 0이면 초를
 * 생략하는데, 명세에서 사용하는 RFC 3339 형식은 초를 필수로 요구하기 때문입니다.
 *
 * <p>요청 본문의 시각은 변환하지 않습니다. 클라이언트가 전달한 시간대를 그대로 해석해야 하기 때문입니다.
 */
@Component
public class KoreanTimeModule extends SimpleModule {

	private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

	public KoreanTimeModule() {
		super("KoreanTimeModule");
		addSerializer(OffsetDateTime.class, new KoreanOffsetDateTimeSerializer());
	}

	static class KoreanOffsetDateTimeSerializer extends ValueSerializer<OffsetDateTime> {

		@Override
		public void serialize(OffsetDateTime value, JsonGenerator generator, SerializationContext context) {
			generator.writeString(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(value.atZoneSameInstant(KOREA)));
		}

	}

}
