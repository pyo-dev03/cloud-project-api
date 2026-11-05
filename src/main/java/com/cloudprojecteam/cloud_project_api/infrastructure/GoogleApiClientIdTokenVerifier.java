package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.config.AdminProperties;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

/**
 * Google 공식 클라이언트 라이브러리를 사용하여 ID 토큰을 검증합니다. 라이브러리가 서명, 발급 대상, 발급자, 만료
 * 여부를 검증하며, Google 공개키는 응답에 지정된 캐시 유효 기간에 따라 관리합니다.
 *
 * <p>공개키 조회에 실패하면 외부 의존 서비스 장애로 처리합니다. 토큰의 서명이나 형식이 유효하지 않거나 검증 결과가
 * {@code null}이면 인증 실패로 처리합니다.
 *
 * <p>계정의 소속 도메인은 이메일 주소가 아닌 ID 토큰의 도메인 클레임으로 확인합니다. Google 공식 문서에서도 이메일
 * 도메인만으로는 조직 소속 여부를 판단할 수 없다고 안내하기 때문입니다.
 */
@Component
public class GoogleApiClientIdTokenVerifier implements AdminIdTokenVerifier {

	private static final String HOSTED_DOMAIN_CLAIM = "hd";

	private final com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier verifier;

	GoogleApiClientIdTokenVerifier(AdminProperties adminProperties) {
		Assert.hasText(adminProperties.googleClientId(), "admin.google-client-id must be configured");
		this.verifier = new com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier.Builder(
				new NetHttpTransport(), GsonFactory.getDefaultInstance())
						.setAudience(List.of(adminProperties.googleClientId()))
						.build();
	}

	@Override
	public VerifiedGoogleAccount verify(String idToken) {
		GoogleIdToken verified = verifyToken(idToken);
		if (verified == null) {
			throw new ApiException(ErrorCode.AUTH_INVALID_GOOGLE_TOKEN);
		}
		GoogleIdToken.Payload payload = verified.getPayload();
		Object hostedDomain = payload.get(HOSTED_DOMAIN_CLAIM);
		return new VerifiedGoogleAccount(payload.getEmail(),
				hostedDomain instanceof String domain ? domain : null);
	}

	private GoogleIdToken verifyToken(String idToken) {
		try {
			return this.verifier.verify(idToken);
		}
		catch (IOException exception) {
			throw new ApiException(ErrorCode.COMMON_SERVICE_UNAVAILABLE);
		}
		catch (GeneralSecurityException | IllegalArgumentException exception) {
			throw new ApiException(ErrorCode.AUTH_INVALID_GOOGLE_TOKEN);
		}
	}

}
