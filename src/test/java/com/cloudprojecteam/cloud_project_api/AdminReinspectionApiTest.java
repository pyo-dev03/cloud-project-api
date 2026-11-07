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
class AdminReinspectionApiTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private static final OffsetDateTime REQUESTED_AT = OffsetDateTime.parse("2026-10-30T12:00:00+09:00");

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
	void pendingRequestsAreResolvedIntoOnePublicResult() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		this.spaces.insertReinspectionRequest(spaceId, UUID.randomUUID(), List.of("TABLE_FACILITY"), REQUESTED_AT);
		this.spaces.insertReinspectionRequest(spaceId, UUID.randomUUID(), List.of("ETC", "TIME_MOOD"), REQUESTED_AT);

		HttpResponse<String> response = resolve(spaceId, "{ \"result\": \"  시간을 고쳤어요  \", \"makePrivate\": false }");

		assertThat(response.statusCode()).isEqualTo(200);
		JsonNode space = JSON.readTree(response.body());
		assertThat(space.get("isPublic").asBoolean()).isTrue();
		assertThat(space.get("pendingReinspections")).isEmpty();
		assertThat(space.has("reinspectionResults")).isFalse();
		assertThat(space.get("lastResolvedAt").isNull()).isFalse();
		assertThat(space.get("history").get("lastModified").get("at").asString())
				.isEqualTo(space.get("lastResolvedAt").asString());
		assertThat(space.get("history").get("lastModified").get("by").get("name").asString()).isEqualTo("Test Admin");
		JsonNode result = JSON.readTree(get("/api/spaces/" + spaceId).body()).get("reinspectionResults").get(0);
		assertThat(result.get("result").asString()).isEqualTo("시간을 고쳤어요");
		assertThat(result.get("categories").valueStream().map(JsonNode::asString).toList())
				.containsExactly("TIME_MOOD", "TABLE_FACILITY", "ETC");
	}

	@Test
	void resolvingWithoutPendingRequestIsConflict() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		this.spaces.insertReinspectionRequest(spaceId, UUID.randomUUID(), List.of("ETC"), REQUESTED_AT);
		resolve(spaceId, "{ \"result\": \"확인했어요\", \"makePrivate\": false }");

		HttpResponse<String> response = resolve(spaceId, "{ \"result\": \"다시 확인\", \"makePrivate\": false }");

		assertThat(response.statusCode()).isEqualTo(409);
		assertThat(response.body()).contains("REINSPECTION_NOTHING_PENDING");
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from reinspection_results", Integer.class))
				.isEqualTo(1);
	}

	@Test
	void spaceIsMadePrivateTogetherWithResolution() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		this.spaces.insertReinspectionRequest(spaceId, UUID.randomUUID(), List.of("CLOSED_MOVED"), REQUESTED_AT);

		HttpResponse<String> response = resolve(spaceId, "{ \"result\": \"폐쇄되었어요\", \"makePrivate\": true }");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(JSON.readTree(response.body()).get("isPublic").asBoolean()).isFalse();
		assertThat(get("/api/spaces/" + spaceId).statusCode()).isEqualTo(404);
		assertThat(this.jdbcTemplate.queryForList("select type from space_activities where space_id = ?", String.class,
				spaceId)).contains("REINSPECTION_RESOLVE", "VISIBILITY_CHANGE");
	}

	@Test
	void invalidRequestIsRejected() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		HttpResponse<String> response = resolve(spaceId, "{ \"result\": \"   \" }");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body())
			.contains("{\"field\":\"result\",\"reason\":\"length must be between 1 and 200\"}")
			.contains("{\"field\":\"makePrivate\",\"reason\":\"must not be null\"}");
	}

	@Test
	void unknownSpaceIsNotFound() throws Exception {
		HttpResponse<String> response = resolve(UUID.randomUUID(), "{ \"result\": \"확인\", \"makePrivate\": false }");

		assertThat(response.statusCode()).isEqualTo(404);
	}

	private HttpResponse<String> resolve(UUID spaceId, String body) throws Exception {
		return send(HttpRequest.newBuilder(uri("/api/admin/spaces/" + spaceId + "/reinspections/resolve"))
				.header("Content-Type", "application/json")
				.header("Cookie", "khu_admin_sid=" + this.adminSessionCodec.encode("test-admin@example.com"))
				.POST(BodyPublishers.ofString(body, UTF_8)));
	}

	private HttpResponse<String> get(String path) throws Exception {
		return send(HttpRequest.newBuilder(uri(path)).GET());
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

	private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
		return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString(UTF_8));
	}

}
