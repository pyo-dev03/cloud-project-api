package com.cloudprojecteam.cloud_project_api.common;

import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.UUID;

/**
 * UUID 버전 7 형식의 식별자를 생성합니다. 앞쪽 48비트에 생성 시각을 포함하고 나머지 비트에 임의 값을 사용하므로
 * 식별자 값에 생성 시각에 따른 순서가 반영됩니다.
 *
 * <p>식별자는 데이터베이스가 아닌 애플리케이션에서 생성합니다. 사진 식별자는 객체 저장소의 객체 이름에
 * 사용되므로 데이터베이스에 저장하기 전에 생성해야 합니다.
 *
 * <p>다른 도메인의 식별자도 동일한 생성기를 사용하여 식별자 생성 방식을 한곳에서 관리합니다.
 */
public final class UuidV7 {

	private static final SecureRandom RANDOM = new SecureRandom();

	private static final int TIMESTAMP_BYTES = 6;

	private UuidV7() {
	}

	public static UUID generate() {
		byte[] value = new byte[16];
		RANDOM.nextBytes(value);
		long timestamp = System.currentTimeMillis();
		for (int index = 0; index < TIMESTAMP_BYTES; index++) {
			value[index] = (byte) (timestamp >>> (8 * (TIMESTAMP_BYTES - 1 - index)));
		}
		value[6] = (byte) ((value[6] & 0x0F) | 0x70);
		value[8] = (byte) ((value[8] & 0x3F) | 0x80);
		ByteBuffer buffer = ByteBuffer.wrap(value);
		return new UUID(buffer.getLong(), buffer.getLong());
	}

}
