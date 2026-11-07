package com.cloudprojecteam.cloud_project_api;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.SpaceTestData.NewSpace;
import com.cloudprojecteam.cloud_project_api.common.AdminSessionCodec;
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
class AdminSpaceSectionApiTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	private static final JsonMapper JSON = JsonMapper.builder().build();

	@LocalServerPort
	private int port;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private AdminSessionCodec adminSessionCodec;

	private SpaceTestData spaces;

	@BeforeEach
	void clearSpaces() {
		this.spaces = new SpaceTestData(this.jdbcTemplate);
		this.spaces.clear();
	}

	@Test
	void rulesAreReplacedAndRecordedAsLastModification() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace().name("그대로인 이름"));

		HttpResponse<String> response = put(spaceId, "rules", """
				{ "isCafe": true, "talkAllowed": true, "hours": { "open": "09:00", "close": "21:30" },
				  "noiseLevel": "LOUD" }
				""");

		assertThat(response.statusCode()).isEqualTo(200);
		JsonNode space = JSON.readTree(response.body());
		assertThat(space.get("rules").get("hours").get("close").asString()).isEqualTo("21:30");
		assertThat(space.get("rules").get("noiseLevel").asString()).isEqualTo("LOUD");
		assertThat(space.get("location").get("name").asString()).isEqualTo("그대로인 이름");
		assertThat(space.get("history").get("lastModified").get("by").get("name").asString()).isEqualTo("Test Admin");
		assertThat(this.jdbcTemplate.queryForObject(
				"select section from space_activities where space_id = ? and type = 'SECTION_UPDATE'", String.class,
				spaceId)).isEqualTo("RULES");
	}

	@Test
	void sameValuesAreRecordedEveryTime() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		String impressions = "{ \"pros\": \"장점\", \"cons\": \"단점\", \"note\": \"비고\" }";

		put(spaceId, "impressions", impressions);
		put(spaceId, "impressions", impressions);

		assertThat(this.jdbcTemplate.queryForObject(
				"select count(*) from space_activities where space_id = ? and type = 'SECTION_UPDATE'", Integer.class,
				spaceId)).isEqualTo(2);
	}

	@Test
	void locationChangeUpdatesBuildingAndValidatesFloor() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		HttpResponse<String> invalid = put(spaceId, "location", location(SpaceTestData.SPORTS, 99));
		HttpResponse<String> moved = put(spaceId, "location", location(SpaceTestData.SPORTS, 2));

		assertThat(invalid.statusCode()).isEqualTo(400);
		assertThat(invalid.body()).contains("\"field\":\"floor\"");
		assertThat(moved.statusCode()).isEqualTo(200);
		JsonNode space = JSON.readTree(moved.body());
		assertThat(space.get("building").get("name").asString()).isEqualTo("체육대학관");
		assertThat(space.get("location").get("purposes").valueStream().map(JsonNode::asString).toList())
				.containsExactly("TEAM");
	}

	@Test
	void facilitiesRecalculateChargeableRatio() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		HttpResponse<String> invalid = put(spaceId, "facilities", facilities(4, 5));
		HttpResponse<String> updated = put(spaceId, "facilities", facilities(4, 1));

		assertThat(invalid.statusCode()).isEqualTo(400);
		assertThat(invalid.body()).contains("chargeableTables");
		assertThat(JSON.readTree(updated.body()).get("chargeableRatio").asInt()).isEqualTo(25);
	}

	@Test
	void photosAreReplacedAndExcludedPhotoIsScheduledForDeletion() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		UUID entrance = this.spaces.photoId(spaceId, "ENTRANCE");
		UUID approach = this.spaces.photoId(spaceId, "APPROACH");
		UUID oldInside = this.spaces.photoId(spaceId, "INSIDE");
		UUID newInside = this.spaces.insertUnattachedPhoto();

		HttpResponse<String> response = put(spaceId, "photos", photos(approach, entrance, newInside, oldInside));

		assertThat(response.statusCode()).isEqualTo(200);
		JsonNode photos = JSON.readTree(response.body()).get("photos");
		assertThat(photos.get("entrance").get("id").asString()).isEqualTo(approach.toString());
		assertThat(photos.get("approach").get("id").asString()).isEqualTo(entrance.toString());
		assertThat(photos.get("inside").get("id").asString()).isEqualTo(newInside.toString());
		assertThat(photos.get("extras").get(0).get("id").asString()).isEqualTo(oldInside.toString());

		HttpResponse<String> withoutExtra = put(spaceId, "photos", photos(approach, entrance, newInside, null));

		assertThat(JSON.readTree(withoutExtra.body()).get("photos").get("extras")).isEmpty();
		assertThat(this.jdbcTemplate.queryForObject(
				"select space_id is null and expires_at is not null from photos where id = ?", Boolean.class,
				oldInside)).isTrue();
	}

	@Test
	void photoOfAnotherSpaceIsRejectedWithoutChangingPhotos() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		UUID otherSpaceId = this.spaces.insert(new NewSpace());
		UUID entrance = this.spaces.photoId(spaceId, "ENTRANCE");
		UUID approach = this.spaces.photoId(spaceId, "APPROACH");
		UUID inside = this.spaces.photoId(spaceId, "INSIDE");

		HttpResponse<String> response = put(spaceId, "photos",
				photos(entrance, approach, this.spaces.photoId(otherSpaceId, "INSIDE"), null));
		HttpResponse<String> duplicated = put(spaceId, "photos", photos(entrance, entrance, inside, null));

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("\"field\":\"inside.id\"");
		assertThat(this.spaces.photoId(spaceId, "INSIDE")).isEqualTo(inside);
		assertThat(duplicated.statusCode()).isEqualTo(400);
		assertThat(duplicated.body()).contains("\"field\":\"approach.id\"");
	}

	@Test
	void unknownSpaceIsNotFoundAndSessionIsRequired() throws Exception {
		HttpResponse<String> missing = put(UUID.randomUUID(), "impressions",
				"{ \"pros\": \"장점\", \"cons\": \"단점\", \"note\": \"비고\" }");
		HttpResponse<String> unauthenticated = CLIENT.send(
				HttpRequest.newBuilder(uri("/api/admin/spaces/" + UUID.randomUUID() + "/impressions"))
					.header("Content-Type", "application/json")
					.PUT(BodyPublishers.ofString("{}"))
					.build(),
				HttpResponse.BodyHandlers.ofString(UTF_8));

		assertThat(missing.statusCode()).isEqualTo(404);
		assertThat(unauthenticated.statusCode()).isEqualTo(401);
	}

	private String location(UUID buildingId, int floor) {
		return """
				{ "name": "새 이름", "buildingId": "%s", "floor": %d, "locationDetail": "입구 옆", "purposes": ["TEAM"] }
				""".formatted(buildingId, floor);
	}

	private String facilities(int tableCount, int chargeableTables) {
		return """
				{ "tableCount": %d, "maxSeatsPerTable": 4, "chargeableTables": %d, "freeWifi": true }
				""".formatted(tableCount, chargeableTables);
	}

	private String photos(UUID entrance, UUID approach, UUID inside, UUID extra) {
		String extras = extra != null ? "[{ \"id\": \"" + extra + "\" }]" : "[]";
		return """
				{ "entrance": { "id": "%s" }, "approach": { "id": "%s" }, "inside": { "id": "%s" }, "extras": %s }
				""".formatted(entrance, approach, inside, extras);
	}

	private HttpResponse<String> put(UUID spaceId, String section, String body) throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(uri("/api/admin/spaces/" + spaceId + "/" + section))
				.header("Content-Type", "application/json")
				.header("Cookie", "khu_admin_sid=" + this.adminSessionCodec.encode("test-admin@example.com"))
				.PUT(BodyPublishers.ofString(body, UTF_8))
				.build(), HttpResponse.BodyHandlers.ofString(UTF_8));
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

}
