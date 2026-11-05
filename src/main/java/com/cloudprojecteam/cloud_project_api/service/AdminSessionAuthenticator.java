package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.AdminSession;
import com.cloudprojecteam.cloud_project_api.common.AdminSessionCodec;
import com.cloudprojecteam.cloud_project_api.domain.Admin;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 관리자 세션 쿠키를 검증하여 요청을 보낸 관리자를 식별합니다.
 *
 * <p>세션 값의 서명과 만료 여부를 확인한 후 해당 계정이 관리자 허용 목록에 등록되어 있는지 다시 검증합니다. 두 검증을
 * 모두 통과한 경우에만 관리자 정보를 반환합니다.
 *
 * <p>별도의 세션 저장소를 사용하지 않으므로 세션 값의 형식이 올바르지 않거나 서명이 일치하지 않거나 만료된 경우
 * 유효하지 않은 세션으로 처리합니다. 허용 목록을 요청마다 다시 확인하므로 목록에서 제외된 관리자는 별도의 세션 무효화
 * 처리 없이 다음 요청부터 접근이 차단됩니다.
 *
 * <p>API 명세에서는 세션 검증 실패와 허용 목록 제외를 동일한 에러 코드로 정의합니다. 따라서 실패 원인을 구분하지 않고
 * 빈 결과를 반환하며, HTTP 상태 코드와 응답 본문은 호출부에서 결정합니다.
 *
 * <p>세션 검증 규칙은 필터가 아닌 이 클래스에서 관리합니다. 유효한 세션을 판단하는 규칙은 HTTP 요청 처리 방식과
 * 독립적이므로 인증 적용 방식이 변경되어도 유지할 수 있어야 합니다. 향후 세션 저장소를 도입하더라도 조회 로직을 이
 * 클래스에만 추가하도록 구성합니다.
 *
 * <p>외부 서비스 호출이 없고 테스트에서 구현을 교체할 필요도 없으므로 별도의 인터페이스는 정의하지 않습니다.
 */
@Service
public class AdminSessionAuthenticator {

	private final AdminSessionCodec adminSessionCodec;

	private final AdminDirectory adminDirectory;

	AdminSessionAuthenticator(AdminSessionCodec adminSessionCodec, AdminDirectory adminDirectory) {
		this.adminSessionCodec = adminSessionCodec;
		this.adminDirectory = adminDirectory;
	}

	public Optional<Admin> authenticate(String sessionValue) {
		if (!StringUtils.hasText(sessionValue)) {
			return Optional.empty();
		}
		return this.adminSessionCodec.decode(sessionValue)
				.map(AdminSession::email)
				.flatMap(this.adminDirectory::findByEmail);
	}

}
