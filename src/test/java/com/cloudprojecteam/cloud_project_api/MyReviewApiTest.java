package com.cloudprojecteam.cloud_project_api;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.SpaceTestData.NewSpace;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MyReviewApiTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	private static final JsonMapper JSON = JsonMapper.builder().build();

	@LocalServerPort
	private int port;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private SpaceTestData spaces;

	@BeforeEach
	void clearSpaces() {
		this.spaces = new SpaceTestData(this.jdbcTemplate);
		this.spaces.clear();
	}

	@Test
	void newSessionHasNoReview() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		HttpResponse<String> response = send(get(spaceId, null));

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.headers().firstValue("Set-Cookie")).get().asString().startsWith("khu_sid=");
		assertThat(JSON.readTree(response.body()).get("review").isNull()).isTrue();
	}

	@Test
	void reviewIsCreatedThenReplacedOnSameDay() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		String cookie = "khu_sid=" + UUID.randomUUID();

		HttpResponse<String> created = send(put(spaceId, cookie, """
				{ "rating": 4, "comment": "  조용해요  " }
				"""));
		HttpResponse<String> replaced = send(put(spaceId, cookie, """
				{ "rating": 5, "comment": "   " }
				"""));
		JsonNode today = JSON.readTree(send(get(spaceId, cookie)).body()).get("review");

		assertThat(created.statusCode()).isEqualTo(201);
		assertThat(created.headers().firstValue("Location")).isEmpty();
		JsonNode createdReview = JSON.readTree(created.body()).get("review");
		assertThat(createdReview.get("comment").asString()).isEqualTo("조용해요");
		assertThat(replaced.statusCode()).isEqualTo(200);
		JsonNode replacedReview = JSON.readTree(replaced.body()).get("review");
		assertThat(replacedReview.get("rating").asInt()).isEqualTo(5);
		assertThat(replacedReview.get("comment").isNull()).isTrue();
		assertThat(replacedReview.get("createdAt").asString()).isEqualTo(createdReview.get("createdAt").asString());
		assertThat(today).isEqualTo(replacedReview);
		JsonNode space = JSON.readTree(send(HttpRequest.newBuilder(uri("/api/spaces/" + spaceId)).GET()).body());
		assertThat(space.get("ratingSummary").get("avg").asDouble()).isEqualTo(5.0);
		assertThat(space.get("ratingSummary").get("count").asInt()).isEqualTo(1);
	}

	@Test
	void otherDeviceCreatesSeparateReview() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		send(put(spaceId, "khu_sid=" + UUID.randomUUID(), "{ \"rating\": 2, \"comment\": null }"));
		HttpResponse<String> other = send(put(spaceId, "khu_sid=" + UUID.randomUUID(),
				"{ \"rating\": 4, \"comment\": null }"));

		assertThat(other.statusCode()).isEqualTo(201);
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from reviews", Integer.class)).isEqualTo(2);
	}

	@Test
	void privateSpaceIsNotFound() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace().privateSpace());

		HttpResponse<String> response = send(put(spaceId, null, "{ \"rating\": 4, \"comment\": null }"));

		assertThat(response.statusCode()).isEqualTo(404);
		assertThat(response.body()).contains("SPACE_NOT_FOUND");
	}

	@Test
	void invalidReviewIsRejected() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		HttpResponse<String> response = send(put(spaceId, null,
				"{ \"rating\": 6, \"comment\": \"" + "가".repeat(201) + "\" }"));

		assertThat(response.statusCode()).isEqualTo(400);
		JsonNode fields = JSON.readTree(response.body()).get("error").get("details").get("fields");
		assertThat(fields.valueStream().map(field -> field.get("field").asString() + ": " + field.get("reason").asString())
				.toList()).containsExactlyInAnyOrder("rating: must be between 1 and 5",
						"comment: must be at most 200 characters");
	}

	@Test
	void writesPerSessionAreLimited() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		String cookie = "khu_sid=" + UUID.randomUUID();
		for (int attempt = 0; attempt < 10; attempt++) {
			assertThat(send(put(spaceId, cookie, "{ \"rating\": 3, \"comment\": null }")).statusCode()).isLessThan(300);
		}

		HttpResponse<String> limited = send(put(spaceId, cookie, "{ \"rating\": 3, \"comment\": null }"));

		assertThat(limited.statusCode()).isEqualTo(429);
		assertThat(limited.headers().firstValue("Retry-After")).isPresent();
		assertThat(limited.body()).contains("COMMON_RATE_LIMITED");
	}

	@Test
	void rolledBackWritesAreCounted() throws Exception {
		UUID missingSpaceId = UUID.randomUUID();
		String cookie = "khu_sid=" + UUID.randomUUID();
		for (int attempt = 0; attempt < 10; attempt++) {
			assertThat(send(put(missingSpaceId, cookie, "{ \"rating\": 3, \"comment\": null }")).statusCode())
					.isEqualTo(404);
		}

		HttpResponse<String> limited = send(put(missingSpaceId, cookie, "{ \"rating\": 3, \"comment\": null }"));

		assertThat(limited.statusCode()).isEqualTo(429);
	}

	private HttpRequest.Builder get(UUID spaceId, String cookie) {
		HttpRequest.Builder request = HttpRequest.newBuilder(uri("/api/spaces/" + spaceId + "/my-review")).GET();
		return cookie != null ? request.header("Cookie", cookie) : request;
	}

	private HttpRequest.Builder put(UUID spaceId, String cookie, String body) {
		HttpRequest.Builder request = HttpRequest.newBuilder(uri("/api/spaces/" + spaceId + "/my-review"))
				.header("Content-Type", "application/json")
				.PUT(BodyPublishers.ofString(body, UTF_8));
		return cookie != null ? request.header("Cookie", cookie) : request;
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

	private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
		return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString(UTF_8));
	}

}
