package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiErrorResponse.InvalidField;
import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.config.PhotoProperties;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.stereotype.Service;

/**
 * 업로드된 이미지를 검증하고 WebP 형식으로 변환합니다.
 *
 * <p>이미지 읽기 플러그인은 명시적으로 선택합니다. 네이티브 구현과 순수 Java 구현이 함께 등록되어 있어 자동
 * 선택에 맡기면 사용할 구현이 보장되지 않기 때문입니다. 신뢰할 수 없는 입력 이미지는 순수 Java 구현으로
 * 해석합니다.
 *
 * <p>픽셀 수는 이미지 전체를 디코딩하기 전에 헤더를 읽어 확인합니다. 상한을 초과하는 이미지는 전체 픽셀
 * 데이터를 메모리에 적재하지 않고 거부합니다.
 *
 * <p>이미지의 긴 변이 지정된 상한을 초과하면 비율을 유지하며 축소합니다. 원본은 보관하지 않으며, 변환 결과의
 * 색상 구성을 일관되게 유지하기 위해 축소하지 않는 이미지도 동일한 렌더링 과정을 거칩니다.
 */
@Service
public class PhotoImageConverter {

	public static final String FILE_FIELD = "file";

	private static final String WEBP_FORMAT_NAME = "webp";

	private static final int LONG_SIDE_LIMIT = 1600;

	private static final String NATIVE_PLUGIN_PACKAGE = "com.luciad.imageio.webp";

	private final long maxPixels;

	PhotoImageConverter(PhotoProperties photoProperties) {
		this.maxPixels = photoProperties.maxPixels();
	}

	public byte[] toWebp(byte[] source) {
		try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(source))) {
			ImageReader reader = findReader(input);
			try {
				reader.setInput(input, true, true);
				verifyPixelCount(reader);
				return encode(resize(reader.read(0)));
			}
			finally {
				reader.dispose();
			}
		}
		catch (IOException exception) {
			throw validationFailed("must be a decodable image");
		}
	}

	private ImageReader findReader(ImageInputStream input) {
		Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
		while (readers.hasNext()) {
			ImageReader reader = readers.next();
			if (!reader.getClass().getName().startsWith(NATIVE_PLUGIN_PACKAGE)) {
				return reader;
			}
			reader.dispose();
		}
		throw validationFailed("must be image/jpeg, image/png or image/webp");
	}

	private void verifyPixelCount(ImageReader reader) throws IOException {
		long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
		if (pixels > this.maxPixels) {
			throw validationFailed("must be at most " + this.maxPixels / 1_000_000 + " megapixels");
		}
	}

	private BufferedImage resize(BufferedImage source) {
		int longSide = Math.max(source.getWidth(), source.getHeight());
		double scale = longSide > LONG_SIDE_LIMIT ? (double) LONG_SIDE_LIMIT / longSide : 1.0;
		int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
		int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
		BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_3BYTE_BGR);
		Graphics2D graphics = target.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		graphics.drawImage(source, 0, 0, width, height, null);
		graphics.dispose();
		return target;
	}

	private byte[] encode(BufferedImage image) throws IOException {
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		if (!ImageIO.write(image, WEBP_FORMAT_NAME, output)) {
			throw new IllegalStateException("No WebP image writer is registered");
		}
		return output.toByteArray();
	}

	private ApiException validationFailed(String reason) {
		return new ApiException(ErrorCode.COMMON_VALIDATION_FAILED, List.of(new InvalidField(FILE_FIELD, reason)));
	}

}
