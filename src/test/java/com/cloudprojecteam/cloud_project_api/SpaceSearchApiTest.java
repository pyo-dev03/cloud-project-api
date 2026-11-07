package com.cloudprojecteam.cloud_project_api;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.SpaceTestData.NewSpace;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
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
class SpaceSearchApiTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private static final String ORIGIN = "building:" + SpaceTestData.ENGINEERING;

	// 검색 기준 시각의 `+`는 쿼리 문자열에서 공백으로 해석되므로 인코딩해서 전달합니다.
	private static final String AFTERNOON = "2026-11-02T14:00:00%2B09:00";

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
	void candidatesAreSortedByAverageScoreOfSortKeys() throws Exception {
		UUID near = this.spaces.insert(new NewSpace().name("가까운 공간").tables(10, 4, 0));
		UUID far = this.spaces.insert(
				new NewSpace().name("먼 공간").building(SpaceTestData.FOREIGN_LANGUAGE).tables(10, 4, 10));

		JsonNode nearOnly = search("purpose=SOLO&headcount=1&searchedAt=" + AFTERNOON);
		JsonNode nearAndCharge = search("purpose=SOLO&headcount=1&sort=NEAR,CHARGE&searchedAt=" + AFTERNOON);

		assertThat(ids(nearOnly)).containsExactly(near.toString(), far.toString());
		assertThat(ids(nearAndCharge)).containsExactly(far.toString(), near.toString());
		JsonNode first = nearOnly.get("candidates").get(0);
		assertThat(nearOnly.get("total").asInt()).isEqualTo(2);
		assertThat(nearOnly.get("searchedAt").asString()).isEqualTo("2026-11-02T14:00:00+09:00");
		assertThat(nearOnly.get("alternatives")).isEmpty();
		assertThat(first.get("rank").asInt()).isEqualTo(1);
		assertThat(first.get("distanceM").asInt()).isZero();
		assertThat(first.get("walkMin").asInt()).isZero();
		assertThat(first.get("location").get("name").asString()).isEqualTo("가까운 공간");
		assertThat(first.get("ratingSummary").get("count").asInt()).isZero();
		JsonNode second = nearOnly.get("candidates").get(1);
		assertThat(second.get("rank").asInt()).isEqualTo(2);
		assertThat(second.get("walkMin").asInt()).isEqualTo((int) Math.ceil(second.get("distanceM").asInt() / 70.0));
	}

	@Test
	void spacesNotMatchingConditionsAreExcluded() throws Exception {
		UUID matched = this.spaces.insert(new NewSpace().hours(540, 1320));
		this.spaces.insert(new NewSpace().purposes("TEAM"));
		this.spaces.insert(new NewSpace().tables(10, 1, 5));
		this.spaces.insert(new NewSpace().noiseLevel("NORMAL"));
		this.spaces.insert(new NewSpace().privateSpace());

		JsonNode beforeLastArrival = search(
				"purpose=SOLO&headcount=2&require=QUIET&searchedAt=2026-11-02T21:00:00%2B09:00");
		JsonNode afterLastArrival = search(
				"purpose=SOLO&headcount=2&require=QUIET&searchedAt=2026-11-02T21:01:00%2B09:00");

		assertThat(ids(beforeLastArrival)).containsExactly(matched.toString());
		assertThat(afterLastArrival.get("total").asInt()).isZero();
	}

	@Test
	void alternativesAreReturnedWhenNoSpaceMatches() throws Exception {
		this.spaces.insert(new NewSpace().noiseLevel("NORMAL").tables(10, 4, 0));
		this.spaces.insert(new NewSpace().noiseLevel("NORMAL").tables(10, 4, 3));
		this.spaces.insert(new NewSpace().tables(10, 1, 5));

		JsonNode body = search("purpose=SOLO&headcount=2&require=QUIET,CHARGE&searchedAt=" + AFTERNOON);

		assertThat(body.get("total").asInt()).isZero();
		assertThat(body.get("candidates")).isEmpty();
		JsonNode alternatives = body.get("alternatives");
		assertThat(alternatives.valueStream().map(alternative -> alternative.get("type").asString()).toList())
				.containsExactly("CLEAR_REQUIREMENTS", "DROP_REQUIREMENT", "DECREASE_HEADCOUNT");
		JsonNode clear = alternatives.get(0);
		assertThat(clear.get("count").asInt()).isEqualTo(2);
		assertThat(clear.has("requirement")).isFalse();
		assertThat(clear.has("headcount")).isFalse();
		assertThat(clear.get("query").get("require")).isEmpty();
		assertThat(clear.get("query").get("sort").get(0).asString()).isEqualTo("NEAR");
		assertThat(clear.get("query").get("searchedAt").asString()).isEqualTo("2026-11-02T14:00:00+09:00");
		assertThat(clear.get("query").get("origin").asString()).isEqualTo(ORIGIN);
		JsonNode drop = alternatives.get(1);
		assertThat(drop.get("requirement").asString()).isEqualTo("QUIET");
		assertThat(drop.get("query").get("require").get(0).asString()).isEqualTo("CHARGE");
		JsonNode decrease = alternatives.get(2);
		assertThat(decrease.get("headcount").asInt()).isEqualTo(1);
		assertThat(decrease.get("query").get("headcount").asInt()).isEqualTo(1);
	}

	@Test
	void decreaseHeadcountSuggestsLargestHeadcountWithCandidates() throws Exception {
		this.spaces.insert(new NewSpace().tables(10, 2, 5));
		this.spaces.insert(new NewSpace().tables(10, 2, 5));

		JsonNode body = search("purpose=SOLO&headcount=4&searchedAt=" + AFTERNOON);

		JsonNode alternatives = body.get("alternatives");
		assertThat(alternatives).hasSize(1);
		JsonNode decrease = alternatives.get(0);
		assertThat(decrease.get("type").asString()).isEqualTo("DECREASE_HEADCOUNT");
		assertThat(decrease.get("headcount").asInt()).isEqualTo(2);
		assertThat(decrease.get("count").asInt()).isEqualTo(2);
		assertThat(decrease.get("query").get("headcount").asInt()).isEqualTo(2);
	}

	@Test
	void coordinatesOutOfRangeAreRejected() throws Exception {
		HttpResponse<String> response = get("/api/spaces/search?origin=geo:91,127.0805&purpose=SOLO&headcount=1");

		assertThat(response.statusCode()).isEqualTo(400);
		JsonNode field = JSON.readTree(response.body()).get("error").get("details").get("fields").get(0);
		assertThat(field.get("field").asString()).isEqualTo("origin");
		assertThat(field.get("reason").asString())
			.isEqualTo("latitude must be between -90 and 90 and longitude between -180 and 180");
	}

	@Test
	void invalidParametersAreReportedTogether() throws Exception {
		HttpResponse<String> response = get(
				"/api/spaces/search?origin=" + ORIGIN + "&purpose=SOLO&headcount=11&require=QUIET,QUIET");

		assertThat(response.statusCode()).isEqualTo(400);
		JsonNode fields = JSON.readTree(response.body()).get("error").get("details").get("fields");
		assertThat(fields.valueStream().map(field -> field.get("field").asString() + ": " + field.get("reason").asString())
				.toList()).containsExactlyInAnyOrder("headcount: must be between 1 and 10",
						"require: must not contain duplicates");
	}

	@Test
	void missingAndMalformedParametersAreRejected() throws Exception {
		HttpResponse<String> response = get("/api/spaces/search?origin=building:abc&headcount=1");

		assertThat(response.statusCode()).isEqualTo(400);
		JsonNode fields = JSON.readTree(response.body()).get("error").get("details").get("fields");
		assertThat(fields.valueStream().map(field -> field.get("field").asString() + ": " + field.get("reason").asString())
				.toList()).containsExactlyInAnyOrder("origin: must match building:{uuid} or geo:{lat},{lng}",
						"purpose: must not be null");
	}

	@Test
	void unknownOriginBuildingIsNotFound() throws Exception {
		HttpResponse<String> response = get("/api/spaces/search?origin=building:" + UUID.randomUUID()
				+ "&purpose=SOLO&headcount=1");

		assertThat(response.statusCode()).isEqualTo(404);
		assertThat(response.body()).contains("BUILDING_NOT_FOUND");
	}

	@Test
	void coordinateOriginIsAccepted() throws Exception {
		this.spaces.insert(new NewSpace());

		JsonNode body = search("purpose=SOLO&headcount=1", "geo:37.245090,127.077657");

		assertThat(body.get("candidates").get(0).get("distanceM").asInt()).isPositive();
	}

	private JsonNode search(String query) throws Exception {
		return search(query, ORIGIN);
	}

	private JsonNode search(String query, String origin) throws Exception {
		HttpResponse<String> response = get("/api/spaces/search?origin=" + origin + "&" + query);
		assertThat(response.statusCode()).isEqualTo(200);
		return JSON.readTree(response.body());
	}

	private java.util.List<String> ids(JsonNode body) {
		return body.get("candidates").valueStream().map(candidate -> candidate.get("id").asString()).toList();
	}

	private HttpResponse<String> get(String path) throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path)).GET().build(),
				HttpResponse.BodyHandlers.ofString(UTF_8));
	}

}
