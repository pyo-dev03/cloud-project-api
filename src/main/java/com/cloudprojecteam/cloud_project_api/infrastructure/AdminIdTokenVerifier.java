package com.cloudprojecteam.cloud_project_api.infrastructure;

/**
 * Google ID 토큰을 검증하고 인증된 계정 정보를 반환합니다.
 *
 * <p>Google 공개키 조회에 외부 호출이 필요하므로 테스트에서 검증 동작을 대체할 수 있도록 인터페이스와 구현을
 * 분리합니다. 향후 토큰 검증 방식을 변경할 때도 호출부에 미치는 영향을 최소화하기 위한 설계입니다.
 *
 * <p>구현체는 다음 예외 처리 규약을 준수해야 합니다.
 *
 * <ul>
 * <li>토큰이 유효하지 않으면 인증 실패에 해당하는 공통 예외를 발생시킵니다.
 * <li>Google 공개키를 조회할 수 없으면 외부 의존 서비스 장애에 해당하는 공통 예외를 발생시킵니다.
 * </ul>
 */
public interface AdminIdTokenVerifier {

	VerifiedGoogleAccount verify(String idToken);

}
