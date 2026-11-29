package com.cloudprojecteam.cloud_project_api.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.config.PhotoProperties;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/**
 * 휴대폰으로 찍은 사진이 갤러리 앱에서 보이는 방향 그대로 저장되는지 검증합니다.
 *
 * <p>휴대폰 카메라는 휴대폰을 어떻게 들고 찍었든 픽셀을 항상 같은 방향으로 저장하고, 화면에 보여 줄 방향은 사진
 * 파일에 따로 기록합니다. 갤러리 앱은 이 기록을 보고 사진을 돌려서 보여 주므로, 서버도 같은 방향으로 돌려서
 * 저장해야 합니다.
 *
 * <p>{@code photos} 디렉터리의 사진은 모두 위쪽이 하늘(파란색), 아래쪽이 땅(초록색)인 장면입니다. 휴대폰을 든
 * 방향만 다르게 해서 저장했으며, 미리보기 같은 갤러리 앱으로 열면 모두 하늘이 위에 보입니다.
 */
class PhotoImageConverterTest {

	private static final Color SKY = new Color(70, 130, 220);

	private static final Color GROUND = new Color(60, 160, 80);

	private final PhotoImageConverter converter = new PhotoImageConverter(
			new PhotoProperties("bucket", "cdn.example.com", 30_000_000, 2, Duration.ofSeconds(10)));

	@Test
	void portraitPhotoIsStoredUpright() throws IOException {
		BufferedImage photo = upload("portrait.jpg");

		assertPortrait(photo);
		assertSkyOnTop(photo);
	}

	@Test
	void portraitPhotoTakenUpsideDownIsStoredUpright() throws IOException {
		BufferedImage photo = upload("portrait-upside-down.jpg");

		assertPortrait(photo);
		assertSkyOnTop(photo);
	}

	@Test
	void landscapePhotoTakenUpsideDownIsStoredUpright() throws IOException {
		BufferedImage photo = upload("landscape-upside-down.jpg");

		assertLandscape(photo);
		assertSkyOnTop(photo);
	}

	@Test
	void photoWithoutOrientationIsStoredAsIs() throws IOException {
		BufferedImage photo = upload("landscape-without-orientation.jpg");

		assertLandscape(photo);
		assertSkyOnTop(photo);
	}

	private BufferedImage upload(String filename) throws IOException {
		byte[] original = new ClassPathResource("photos/" + filename).getContentAsByteArray();
		return ImageIO.read(new ByteArrayInputStream(this.converter.toWebp(original)));
	}

	private static void assertPortrait(BufferedImage photo) {
		assertThat(photo.getHeight()).isGreaterThan(photo.getWidth());
	}

	private static void assertLandscape(BufferedImage photo) {
		assertThat(photo.getWidth()).isGreaterThan(photo.getHeight());
	}

	/**
	 * 사진은 변환하면서 색이 조금씩 달라지므로, 정확히 같은 색인지 대신 하늘색과 땅색 중 어느 쪽에 더 가까운지로
	 * 판단합니다.
	 */
	private static void assertSkyOnTop(BufferedImage photo) {
		Color top = colorAt(photo, photo.getHeight() / 10);
		Color bottom = colorAt(photo, photo.getHeight() * 9 / 10);

		assertThat(distance(top, SKY)).isLessThan(distance(top, GROUND));
		assertThat(distance(bottom, GROUND)).isLessThan(distance(bottom, SKY));
	}

	private static Color colorAt(BufferedImage photo, int y) {
		return new Color(photo.getRGB(photo.getWidth() / 2, y));
	}

	private static int distance(Color a, Color b) {
		return Math.abs(a.getRed() - b.getRed()) + Math.abs(a.getGreen() - b.getGreen())
				+ Math.abs(a.getBlue() - b.getBlue());
	}

}
