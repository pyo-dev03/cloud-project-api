package com.cloudprojecteam.cloud_project_api.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.util.WebUtils;

/**
 * 세션이 필요한 요청에 한해 기기 식별자를 해석하고 세션 쿠키를 발급합니다. 별도의 대상 경로 목록을 관리하지 않고,
 * 기기 식별자를 파라미터로 선언한 처리기에서만 동작하도록 구성합니다. 이를 통해 세션을 사용하지 않는 조회 요청에
 * 쿠키가 발급되는 것을 방지합니다.
 *
 * <p>쿠키가 없거나 쿠키 값이 식별자 형식에 맞지 않으면 새로운 기기로 처리합니다.
 *
 * <p>요청을 처리할 때마다 쿠키를 재발급해 만료 기간을 연장합니다.
 */
@Component
public class DeviceSessionArgumentResolver implements HandlerMethodArgumentResolver {

	private final SessionCookieFactory sessionCookieFactory;

	DeviceSessionArgumentResolver(SessionCookieFactory sessionCookieFactory) {
		this.sessionCookieFactory = sessionCookieFactory;
	}

	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return DeviceSession.class.equals(parameter.getParameterType());
	}

	@Override
	public DeviceSession resolveArgument(MethodParameter parameter, ModelAndViewContainer modelAndViewContainer,
			NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
		HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
		HttpServletResponse response = webRequest.getNativeResponse(HttpServletResponse.class);
		UUID deviceId = readDeviceId(request);
		response.addHeader(HttpHeaders.SET_COOKIE, sessionCookieFactory.userSessionCookie(deviceId).toString());
		return new DeviceSession(deviceId);
	}

	private UUID readDeviceId(HttpServletRequest request) {
		var cookie = WebUtils.getCookie(request, SessionCookieFactory.USER_SESSION_COOKIE_NAME);
		if (cookie == null) {
			return UUID.randomUUID();
		}
		try {
			return UUID.fromString(cookie.getValue());
		}
		catch (IllegalArgumentException exception) {
			return UUID.randomUUID();
		}
	}

}
