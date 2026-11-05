package com.cloudprojecteam.cloud_project_api.common;

import com.cloudprojecteam.cloud_project_api.config.SessionProperties;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

/**
 * 관리자 세션 값을 생성하고 검증합니다. 별도의 세션 저장소를 사용하지 않으며, 관리자 이메일과 만료 시각을 포함한
 * 데이터에 서명하여 쿠키에 저장합니다.
 *
 * <p>API 명세에 따라 로그인과 로그아웃을 제외한 모든 관리자 요청에서 세션 유효성과 허용 목록을 다시 검증합니다.
 * 따라서 허용 목록에서 제외된 관리자는 별도의 세션 무효화 저장소 없이도 다음 요청부터 접근이 차단됩니다.
 *
 * <p>세션을 검증할 때는 서명과 만료 시각을 모두 확인합니다. 하나라도 유효하지 않으면 세션이 없는 것으로 처리하며,
 * 서명 비교에는 실행 시간 차이로 값을 추측하기 어려운 상수 시간 비교 방식을 사용합니다.
 *
 * <p>서명 키는 설정값으로 주입하며, 값이 없으면 애플리케이션 기동에 실패하도록 합니다. 서명 키 없이 세션을
 * 발급하거나 검증하는 상황을 방지하기 위한 조치입니다.
 */
@Component
public class AdminSessionCodec {

	private static final String ALGORITHM = "HmacSHA256";

	private static final String SEPARATOR = "|";

	private static final int PART_COUNT = 3;

	private final SecretKeySpec signingKey;

	private final SessionProperties sessionProperties;

	AdminSessionCodec(SessionProperties sessionProperties) {
		Assert.hasText(sessionProperties.adminSigningKey(), "session.admin-signing-key must be configured");
		this.signingKey = new SecretKeySpec(sessionProperties.adminSigningKey().getBytes(StandardCharsets.UTF_8),
				ALGORITHM);
		this.sessionProperties = sessionProperties;
	}

	public String encode(String email) {
		Instant expiresAt = Instant.now().plus(this.sessionProperties.adminMaxAge());
		String payload = encodeBase64(email) + SEPARATOR + expiresAt.getEpochSecond();
		return payload + SEPARATOR + encodeBase64Bytes(sign(payload));
	}

	public Optional<AdminSession> decode(String value) {
		String[] parts = value.split("\\" + SEPARATOR, -1);
		if (parts.length != PART_COUNT) {
			return Optional.empty();
		}
		String payload = parts[0] + SEPARATOR + parts[1];
		if (!MessageDigest.isEqual(sign(payload), decodeBase64Bytes(parts[2]))) {
			return Optional.empty();
		}
		long expiresAt;
		try {
			expiresAt = Long.parseLong(parts[1]);
		}
		catch (NumberFormatException exception) {
			return Optional.empty();
		}
		if (Instant.now().isAfter(Instant.ofEpochSecond(expiresAt))) {
			return Optional.empty();
		}
		return Optional.of(new AdminSession(new String(decodeBase64Bytes(parts[0]), StandardCharsets.UTF_8)));
	}

	private byte[] sign(String payload) {
		try {
			Mac mac = Mac.getInstance(ALGORITHM);
			mac.init(this.signingKey);
			return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
		}
		catch (NoSuchAlgorithmException | InvalidKeyException exception) {
			throw new IllegalStateException(exception);
		}
	}

	private String encodeBase64(String value) {
		return encodeBase64Bytes(value.getBytes(StandardCharsets.UTF_8));
	}

	private String encodeBase64Bytes(byte[] value) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
	}

	private byte[] decodeBase64Bytes(String value) {
		try {
			return Base64.getUrlDecoder().decode(value);
		}
		catch (IllegalArgumentException exception) {
			return new byte[0];
		}
	}

}
