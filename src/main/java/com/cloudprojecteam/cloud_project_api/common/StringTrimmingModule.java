package com.cloudprojecteam.cloud_project_api.common;

import org.springframework.stereotype.Component;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * 요청 본문에 포함된 모든 문자열의 앞뒤 공백을 제거합니다. 공백 제거 후 빈 문자열이 되면 값이 없는 것으로
 * 처리합니다. 필드마다 동일한 로직을 구현하지 않도록 공통 모듈에서 처리합니다.
 *
 * <p>필수 입력값은 값이 없으면 검증에 실패하고, 선택 입력값은 값이 없는 상태로 저장됩니다. 이는 API 명세에 정의된
 * 처리 방식과 일치합니다.
 *
 * <p>쿼리 파라미터와 경로 변수는 이 모듈의 적용 대상이 아니며, 별도의 형식 검증으로 처리합니다.
 */
@Component
public class StringTrimmingModule extends SimpleModule {

	public StringTrimmingModule() {
		super("StringTrimmingModule");
		addDeserializer(String.class, new TrimmingStringDeserializer());
	}

	static class TrimmingStringDeserializer extends ValueDeserializer<String> {

		@Override
		public String deserialize(JsonParser parser, DeserializationContext context) {
			String value = parser.getValueAsString();
			if (value == null) {
				return null;
			}
			String stripped = value.strip();
			return stripped.isEmpty() ? null : stripped;
		}

	}

}
