package com.cloudprojecteam.cloud_project_api;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.SpaceTestData.NewSpace;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.OffsetDateTime;
import java.util.List;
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
class SpaceApiTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private static final OffsetDateTime BASE_TIME = OffsetDateTime.parse("2026-10-01T10:00:00+09:00");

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
	void publicSpaceIsReturnedWithUserFeedback() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace().tables(10, 8, 8));
		this.spaces.insertReview(spaceId, 4, "첫 후기", BASE_TIME);
		this.spaces.insertReview(spaceId, 5, null, BASE_TIME.plusDays(1));
		this.spaces.insertReview(spaceId, 5, "세 번째", BASE_TIME.plusDays(2));
		this.spaces.insertReview(spaceId, 5, "가장 최근", BASE_TIME.plusDays(3));
		this.spaces.insertResolvedReinspection(spaceId, "이전 결과", BASE_TIME,
				List.of(List.of("ETC")));
		this.spaces.insertResolvedReinspection(spaceId, "최근 결과", BASE_TIME.plusDays(5),
				List.of(List.of("TABLE_FACILITY", "TIME_MOOD"), List.of("TIME_MOOD")));

		HttpResponse<String> response = get("/api/spaces/" + spaceId);

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.headers().firstValue("Set-Cookie")).isEmpty();
		JsonNode space = JSON.readTree(response.body());
		assertThat(space.get("id").asString()).isEqualTo(spaceId.toString());
		assertThat(space.has("isPublic")).isFalse();
		assertThat(space.get("chargeableRatio").asInt()).isEqualTo(80);
		assertThat(space.get("building").get("name").asString()).isEqualTo("공학관");
		assertThat(space.get("photos").get("entrance").get("url").asString()).startsWith("https://");
		assertThat(space.get("ratingSummary").get("avg").asDouble()).isEqualTo(4.8);
		assertThat(space.get("ratingSummary").get("count").asInt()).isEqualTo(4);
		JsonNode reviews = space.get("recentReviews");
		assertThat(reviews.valueStream().map(review -> review.get("rating").asInt()).toList())
				.containsExactly(5, 5, 5);
		assertThat(reviews.get(0).get("comment").asString()).isEqualTo("가장 최근");
		assertThat(reviews.get(2).get("comment").isNull()).isTrue();
		assertThat(reviews.get(0).has("deviceId")).isFalse();
		assertThat(reviews.get(0).get("createdAt").asString()).endsWith("+09:00");
		JsonNode results = space.get("reinspectionResults");
		assertThat(results.valueStream().map(result -> result.get("result").asString()).toList())
				.containsExactly("최근 결과", "이전 결과");
		assertThat(results.get(0).get("categories").valueStream().map(JsonNode::asString).toList())
				.containsExactly("TIME_MOOD", "TABLE_FACILITY");
	}

	@Test
	void spaceWithoutReviewHasEmptyRatingSummary() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		JsonNode space = JSON.readTree(get("/api/spaces/" + spaceId).body());

		assertThat(space.get("ratingSummary").get("avg").isNull()).isTrue();
		assertThat(space.get("ratingSummary").get("count").asInt()).isZero();
		assertThat(space.get("recentReviews")).isEmpty();
		assertThat(space.get("reinspectionResults")).isEmpty();
	}

	@Test
	void privateSpaceIsTreatedAsMissingSpace() throws Exception {
		UUID privateSpaceId = this.spaces.insert(new NewSpace().privateSpace());

		HttpResponse<String> privateSpace = get("/api/spaces/" + privateSpaceId);
		HttpResponse<String> missingSpace = get("/api/spaces/" + UUID.randomUUID());

		assertThat(privateSpace.statusCode()).isEqualTo(404);
		assertThat(privateSpace.body()).isEqualTo(missingSpace.body()).contains("SPACE_NOT_FOUND");
	}

	@Test
	void invalidSpaceIdIsRejected() throws Exception {
		HttpResponse<String> response = get("/api/spaces/not-a-uuid");

		assertThat(response.statusCode()).isEqualTo(400);
		JsonNode field = JSON.readTree(response.body()).get("error").get("details").get("fields").get(0);
		assertThat(field.get("field").asString()).isEqualTo("spaceId");
		assertThat(field.get("reason").asString()).isEqualTo("must be a valid UUID");
	}

	private HttpResponse<String> get(String path) throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path)).GET().build(),
				HttpResponse.BodyHandlers.ofString(UTF_8));
	}

}
