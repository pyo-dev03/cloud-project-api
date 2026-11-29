package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiErrorResponse.InvalidField;
import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.config.PhotoProperties;
import com.drew.imaging.ImageMetadataReader;
import com.drew.imaging.ImageProcessingException;
import com.drew.metadata.MetadataException;
import com.drew.metadata.exif.ExifIFD0Directory;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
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
 *
 * <p>스마트폰 카메라는 세로로 촬영해도 센서 방향 그대로 픽셀을 저장하고, 표시 방향은 EXIF 방향 태그로 따로
 * 기록합니다. 이미지 읽기 기능은 이 태그를 적용하지 않고 변환 결과에는 EXIF가 남지 않으므로, 렌더링할 때 태그에
 * 맞춰 회전·반전을 직접 적용합니다. 태그를 읽지 못하면 회전하지 않고 변환합니다.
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
				return encode(render(reader.read(0), readOrientation(source)));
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

	private BufferedImage render(BufferedImage source, Orientation orientation) {
		int longSide = Math.max(source.getWidth(), source.getHeight());
		double scale = longSide > LONG_SIDE_LIMIT ? (double) LONG_SIDE_LIMIT / longSide : 1.0;
		int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
		int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
		boolean swapsSides = orientation.swapsSides();
		BufferedImage target = new BufferedImage(swapsSides ? height : width, swapsSides ? width : height,
				BufferedImage.TYPE_3BYTE_BGR);
		Graphics2D graphics = target.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		graphics.transform(orientation.transform(width, height));
		graphics.drawImage(source, 0, 0, width, height, null);
		graphics.dispose();
		return target;
	}

	private Orientation readOrientation(byte[] source) {
		try {
			ExifIFD0Directory directory = ImageMetadataReader.readMetadata(new ByteArrayInputStream(source))
				.getFirstDirectoryOfType(ExifIFD0Directory.class);
			if (directory == null || !directory.containsTag(ExifIFD0Directory.TAG_ORIENTATION)) {
				return Orientation.NONE;
			}
			return Orientation.fromExifValue(directory.getInt(ExifIFD0Directory.TAG_ORIENTATION));
		}
		catch (ImageProcessingException | MetadataException | IOException | RuntimeException exception) {
			return Orientation.NONE;
		}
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

	/**
	 * EXIF 방향 태그의 값입니다. 각 이름은 저장된 픽셀을 화면에 보이는 방향으로 맞추기 위해 적용할 변환을
	 * 나타내며, 괄호 안의 숫자는 EXIF 규격에서 정한 태그 값입니다.
	 */
	private enum Orientation {

		NONE(1, false),
		FLIP_HORIZONTAL(2, false),
		ROTATE_180(3, false),
		FLIP_VERTICAL(4, false),
		TRANSPOSE(5, true),
		ROTATE_90_CLOCKWISE(6, true),
		TRANSVERSE(7, true),
		ROTATE_90_COUNTERCLOCKWISE(8, true);

		private final int exifValue;

		private final boolean swapsSides;

		Orientation(int exifValue, boolean swapsSides) {
			this.exifValue = exifValue;
			this.swapsSides = swapsSides;
		}

		static Orientation fromExifValue(int exifValue) {
			for (Orientation orientation : values()) {
				if (orientation.exifValue == exifValue) {
					return orientation;
				}
			}
			return NONE;
		}

		boolean swapsSides() {
			return this.swapsSides;
		}

		/**
		 * 크기를 조정한 원본의 좌표를 화면에 보이는 방향의 좌표로 옮기는 변환을 만듭니다.
		 */
		AffineTransform transform(int width, int height) {
			return switch (this) {
				case NONE -> new AffineTransform();
				case FLIP_HORIZONTAL -> new AffineTransform(-1, 0, 0, 1, width, 0);
				case ROTATE_180 -> new AffineTransform(-1, 0, 0, -1, width, height);
				case FLIP_VERTICAL -> new AffineTransform(1, 0, 0, -1, 0, height);
				case TRANSPOSE -> new AffineTransform(0, 1, 1, 0, 0, 0);
				case ROTATE_90_CLOCKWISE -> new AffineTransform(0, 1, -1, 0, height, 0);
				case TRANSVERSE -> new AffineTransform(0, -1, -1, 0, height, width);
				case ROTATE_90_COUNTERCLOCKWISE -> new AffineTransform(0, -1, 1, 0, 0, width);
			};
		}

	}

}
