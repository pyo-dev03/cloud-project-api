package com.cloudprojecteam.cloud_project_api.common;

import com.cloudprojecteam.cloud_project_api.domain.Admin;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * 공통 인증 필터에서 확인한 관리자 정보를 요청 처리기의 파라미터로 전달합니다. 요청 처리기는 세션 쿠키를 다시 읽거나
 * 세션 값을 별도로 검증하지 않습니다.
 *
 * <p>인증 필터가 적용되지 않은 경로에서 해당 파라미터를 선언하면 전달할 관리자 정보가 존재하지 않습니다. 이는
 * 클라이언트의 인증 실패가 아닌 서버 구성 오류이므로 내부 서버 오류로 처리합니다.
 *
 * <p>사용자 세션은 쿠키에 저장된 기기 식별자를 그대로 사용하지만, 관리자 세션은 허용 목록 검증을 통과해야 식별이
 * 완료됩니다. 따라서 두 세션에서 요청 처리기로 전달하는 정보의 형태를 구분합니다.
 */
@Component
public class AuthenticatedAdminArgumentResolver implements HandlerMethodArgumentResolver {

	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return Admin.class.equals(parameter.getParameterType());
	}

	@Override
	public Admin resolveArgument(MethodParameter parameter, ModelAndViewContainer modelAndViewContainer,
			NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
		HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
		Object authenticatedAdmin = request != null ? request.getAttribute(AdminAuthenticationFilter.AUTHENTICATED_ADMIN)
				: null;
		if (authenticatedAdmin instanceof Admin admin) {
			return admin;
		}
		throw new IllegalStateException(
				"Admin parameter is only available on requests authenticated by AdminAuthenticationFilter");
	}

}
