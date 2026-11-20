package com.cloudprojecteam.cloud_project_api;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.common.AdminSessionCodec;
import com.cloudprojecteam.cloud_project_api.infrastructure.PhotoStorage;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Import({ TestcontainersConfiguration.class, AdminSpaceApiTest.StubStorageConfiguration.class })
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = { "admin.google-client-id=test-client-id",
				"admin.allowed-admins=표정수:pyo@example.com,김현우:kim@example.com,신진수:shin@example.com",
				"session.admin-signing-key=test-admin-signing-key", "photo.bucket=test-bucket",
				"photo.cdn-domain=cdn.example.com", "space.stale-after-days=90" })
class AdminSpaceApiTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private static final String COOKIE_NAME = "khu_admin_sid";

	@LocalServerPort
	private int port;

	@Autowired
	private AdminSessionCodec adminSessionCodec;

	@Autowired
	private StubPhotoStorage photoStorage;

	@Test
	void logoutExpiresSessionCookieWithoutSession() throws Exception {
		HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/admin/auth/logout"))
				.POST(BodyPublishers.noBody()));

		assertThat(response.statusCode()).isEqualTo(204);
		assertThat(response.body()).isEmpty();
		assertThat(response.headers().firstValue("Set-Cookie")).get()
				.asString()
				.startsWith(COOKIE_NAME + "=;")
				.contains("Max-Age=0");
	}

	@Test
	void adminsAreReturnedInKoreanNameOrder() throws Exception {
		JsonNode body = JSON.readTree(authenticatedGet("/api/admin/admins").body());

		assertThat(body.get("admins").valueStream().map(admin -> admin.get("name").asString()).toList())
				.containsExactly("김현우", "신진수", "표정수");
	}

	@Test
	void buildingsAreReturnedWithFloorRange() throws Exception {
		JsonNode body = JSON.readTree(authenticatedGet("/api/admin/buildings").body());

		assertThat(body.get("buildings").size()).isEqualTo(11);
		assertThat(body.get("buildings").valueStream().map(building -> building.get("floorRange").toString()))
				.allMatch("{\"min\":-3,\"max\":15}"::equals);
	}

	@Test
	void spaceIsRegisteredAndQueriedWithKoreanStandardTime() throws Exception {
		String buildingId = firstBuildingId();
		List<String> photoIds = uploadPhotos(3);

		HttpResponse<String> created = send(HttpRequest.newBuilder(uri("/api/admin/spaces"))
				.header("Content-Type", "application/json")
				.header("Cookie", sessionCookie())
				.POST(BodyPublishers.ofString(spaceRequest(buildingId, photoIds, 4, 8), UTF_8)));

		assertThat(created.statusCode()).isEqualTo(201);
		JsonNode space = JSON.readTree(created.body());
		String spaceId = space.get("id").asString();
		assertThat(created.headers().firstValue("Location")).hasValue("/api/admin/spaces/" + spaceId);
		assertThat(space.get("isPublic").asBoolean()).isTrue();
		assertThat(space.get("chargeableRatio").asInt()).isEqualTo(80);
		assertThat(space.get("photos").get("entrance").get("url").asString())
				.isEqualTo("https://cdn.example.com/photos/" + photoIds.get(0) + ".webp");
		assertThat(space.get("history").get("firstSurvey").get("by").get("name").asString()).isEqualTo("신진수");
		assertThat(space.get("history").get("firstSurvey").get("at").asString()).endsWith("+09:00");
		assertThat(space.get("pendingReinspections")).isEmpty();
		assertThat(space.get("lastResolvedAt").isNull()).isTrue();

		JsonNode queried = JSON.readTree(authenticatedGet("/api/admin/spaces/" + spaceId).body());
		assertThat(queried.get("location").get("name").asString()).isEqualTo("중앙도서관 4층 열람실");
		assertThat(queried.get("rules").get("hours").get("close").asString()).isEqualTo("22:00");

		JsonNode list = JSON.readTree(authenticatedGet("/api/admin/spaces").body());
		JsonNode summary = list.get("spaces")
				.valueStream()
				.filter(item -> item.get("id").asString().equals(spaceId))
				.findFirst()
				.orElseThrow();
		assertThat(summary.get("stale").asBoolean()).isFalse();
		assertThat(summary.get("pendingReinspectionCount").asInt()).isZero();
		assertThat(summary.get("building").get("name").isString()).isTrue();
	}

	@Test
	void invalidFloorAndPhotoAreReportedTogether() throws Exception {
		String buildingId = firstBuildingId();
		List<String> photoIds = new ArrayList<>(uploadPhotos(2));
		photoIds.add("0192f5a1-7c3e-7b2a-9f10-3d4e5f6a7dff");

		HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/admin/spaces"))
				.header("Content-Type", "application/json")
				.header("Cookie", sessionCookie())
				.POST(BodyPublishers.ofString(spaceRequest(buildingId, photoIds, 16, 20), UTF_8)));

		assertThat(response.statusCode()).isEqualTo(400);
		JsonNode error = JSON.readTree(response.body()).get("error");
		assertThat(error.get("code").asString()).isEqualTo("COMMON_VALIDATION_FAILED");
		assertThat(error.get("details").get("fields").valueStream().map(field -> field.get("field").asString()).toList())
				.contains("location.floor", "facilities.chargeableTables");
	}

	@Test
	void unsupportedImageTypeIsRejected() throws Exception {
		HttpResponse<String> response = uploadPhoto("note.txt", "text/plain", "hello".getBytes(UTF_8));

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("COMMON_VALIDATION_FAILED").contains("file");
	}

	private List<String> uploadPhotos(int count) throws Exception {
		List<String> ids = new ArrayList<>();
		for (int index = 0; index < count; index++) {
			HttpResponse<String> response = uploadPhoto("photo.png", "image/png", pngBytes());
			assertThat(response.statusCode()).isEqualTo(201);
			JsonNode body = JSON.readTree(response.body());
			assertThat(body.get("expiresAt").asString()).endsWith("+09:00");
			ids.add(body.get("id").asString());
		}
		assertThat(this.photoStorage.uploaded()).hasSizeGreaterThanOrEqualTo(count);
		return ids;
	}

	private HttpResponse<String> uploadPhoto(String filename, String contentType, byte[] content) throws Exception {
		String boundary = "boundary" + System.nanoTime();
		return send(HttpRequest.newBuilder(uri("/api/admin/photos"))
				.header("Content-Type", "multipart/form-data; boundary=" + boundary)
				.header("Cookie", sessionCookie())
				.POST(BodyPublishers.ofByteArray(multipartBody(boundary, filename, contentType, content))));
	}

	private byte[] multipartBody(String boundary, String filename, String contentType, byte[] content)
			throws Exception {
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		body.writeBytes(("--" + boundary + "\r\n").getBytes(UTF_8));
		body.writeBytes(("Content-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n")
				.getBytes(UTF_8));
		body.writeBytes(("Content-Type: " + contentType + "\r\n\r\n").getBytes(UTF_8));
		body.writeBytes(content);
		body.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(UTF_8));
		return body.toByteArray();
	}

	private byte[] pngBytes() throws Exception {
		BufferedImage image = new BufferedImage(2400, 1800, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		graphics.setColor(Color.GRAY);
		graphics.fillRect(0, 0, 2400, 1800);
		graphics.dispose();
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, "png", output);
		return output.toByteArray();
	}

	private String firstBuildingId() throws Exception {
		return JSON.readTree(authenticatedGet("/api/admin/buildings").body())
				.get("buildings")
				.get(0)
				.get("id")
				.asString();
	}

	private String spaceRequest(String buildingId, List<String> photoIds, int floor, int chargeableTables) {
		Map<String, String> values = new LinkedHashMap<>();
		values.put("buildingId", buildingId);
		values.put("entrance", photoIds.get(0));
		values.put("approach", photoIds.get(1));
		values.put("inside", photoIds.get(photoIds.size() - 1));
		return """
				{
				  "surveyorEmail": "shin@example.com",
				  "location": {
				    "name": "중앙도서관 4층 열람실",
				    "buildingId": "%s",
				    "floor": %d,
				    "locationDetail": "엘리베이터에서 내려 왼쪽 끝",
				    "purposes": ["SOLO"]
				  },
				  "photos": {
				    "entrance": { "id": "%s" },
				    "approach": { "id": "%s" },
				    "inside": { "id": "%s" },
				    "extras": []
				  },
				  "rules": {
				    "isCafe": false,
				    "talkAllowed": false,
				    "hours": { "open": "09:00", "close": "22:00" },
				    "noiseLevel": "QUIET"
				  },
				  "facilities": {
				    "tableCount": 10,
				    "maxSeatsPerTable": 8,
				    "chargeableTables": %d,
				    "freeWifi": true
				  },
				  "impressions": {
				    "pros": "테이블마다 콘센트가 있어요.",
				    "cons": "오후에는 자리가 빨리 차요.",
				    "note": "학생증 태그로 들어가요."
				  }
				}
				""".formatted(values.get("buildingId"), floor, values.get("entrance"), values.get("approach"),
				values.get("inside"), chargeableTables);
	}

	private HttpResponse<String> authenticatedGet(String path) throws Exception {
		HttpResponse<String> response = send(
				HttpRequest.newBuilder(uri(path)).header("Cookie", sessionCookie()).GET());
		assertThat(response.statusCode()).isEqualTo(200);
		return response;
	}

	private String sessionCookie() {
		return COOKIE_NAME + "=" + this.adminSessionCodec.encode("shin@example.com");
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

	private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
		return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString(UTF_8));
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class StubStorageConfiguration {

		@Bean
		@Primary
		StubPhotoStorage stubPhotoStorage() {
			return new StubPhotoStorage();
		}

	}

	static class StubPhotoStorage implements PhotoStorage {

		private final List<String> uploaded = new ArrayList<>();

		@Override
		public void upload(String objectKey, byte[] content) {
			this.uploaded.add(objectKey);
		}

		@Override
		public void deleteAll(List<String> objectKeys) {
			this.uploaded.removeAll(objectKeys);
		}

		List<String> uploaded() {
			return List.copyOf(this.uploaded);
		}

	}

}
