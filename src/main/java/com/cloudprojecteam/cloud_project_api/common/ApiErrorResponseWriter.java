package com.cloudprojecteam.cloud_project_api.common;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * 에러 코드를 공통 에러 응답 형식으로 변환하여 서블릿 응답에 직접 작성합니다.
 *
 * <p>필터에서 요청을 거부하는 경우에는 컨트롤러의 공통 예외 처리기를 사용할 수 없습니다. 필터는 요청 처리기가 선택되기
 * 전에 실행되므로 해당 예외 처리기에 도달하지 않기 때문입니다.
 *
 * <p>응답 형식은 공통 에러 응답 모델을 사용하고, 기본 메시지는 에러 코드에 정의된 값을 그대로 적용합니다. 이 클래스는
 * 서블릿 응답 작성만 담당하며 별도의 에러 응답 형식을 정의하지 않습니다.
 */
@Component
public class ApiErrorResponseWriter {

	private final ObjectMapper objectMapper;

	ApiErrorResponseWriter(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public void write(HttpServletResponse response, ErrorCode errorCode) throws IOException {
		response.setStatus(errorCode.status().value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8);
		this.objectMapper.writeValue(response.getWriter(), ApiErrorResponse.of(errorCode, errorCode.defaultMessage()));
	}

}
