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
class MyReinspectionApiTest {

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
	void pendingRequestIsReplacedKeepingIdAndCreatedAt() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		String cookie = "khu_sid=" + UUID.randomUUID();

		HttpResponse<String> created = send(put(spaceId, cookie, """
				{ "categories": ["TIME_MOOD"], "detail": "22시 전에 문을 닫아요" }
				"""));
		HttpResponse<String> replaced = send(put(spaceId, cookie, """
				{ "categories": ["TABLE_FACILITY", "TIME_MOOD"], "detail": "   " }
				"""));

		assertThat(created.statusCode()).isEqualTo(201);
		assertThat(created.headers().firstValue("Location")).isEmpty();
		JsonNode first = JSON.readTree(created.body()).get("reinspection");
		assertThat(replaced.statusCode()).isEqualTo(200);
		JsonNode second = JSON.readTree(replaced.body()).get("reinspection");
		assertThat(second.get("id")).isEqualTo(first.get("id"));
		assertThat(second.get("createdAt")).isEqualTo(first.get("createdAt"));
		assertThat(second.get("categories").valueStream().map(JsonNode::asString).toList())
				.containsExactly("TIME_MOOD", "TABLE_FACILITY");
		assertThat(second.get("detail").isNull()).isTrue();
		assertThat(pendingCount()).isEqualTo(1);
	}

	@Test
	void newRequestIsAcceptedAfterPreviousOneIsResolved() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		String cookie = "khu_sid=" + UUID.randomUUID();
		send(put(spaceId, cookie, "{ \"categories\": [\"ETC\"], \"detail\": null }"));
		UUID resultId = UUID.randomUUID();
		this.jdbcTemplate.update(
				"insert into reinspection_results (id, space_id, result, resolved_at) values (?, ?, '확인', now())",
				resultId, spaceId);
		this.jdbcTemplate.update("update reinspection_requests set result_id = ?", resultId);

		HttpResponse<String> response = send(put(spaceId, cookie, "{ \"categories\": [\"ETC\"], \"detail\": null }"));

		assertThat(response.statusCode()).isEqualTo(201);
		assertThat(pendingCount()).isEqualTo(1);
	}

	@Test
	void pendingRequestIsShownToAdminWithoutRequester() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		send(put(spaceId, "khu_sid=" + UUID.randomUUID(), """
				{ "categories": ["LOCATION_PHOTO", "ENTRY_FOOD"], "detail": "입구가 바뀌었어요" }
				"""));

		HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/admin/spaces/" + spaceId))
				.header("Cookie", "khu_admin_sid=" + this.adminSessionCodec.encode("test-admin@example.com"))
				.GET());

		assertThat(response.statusCode()).isEqualTo(200);
		JsonNode pending = JSON.readTree(response.body()).get("pendingReinspections");
		assertThat(pending.size()).isEqualTo(1);
		assertThat(pending.get(0).get("categories").valueStream().map(JsonNode::asString).toList())
				.containsExactly("LOCATION_PHOTO", "ENTRY_FOOD");
		assertThat(pending.get(0).has("deviceId")).isFalse();
	}

	@Test
	void invalidRequestIsRejected() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		HttpResponse<String> empty = send(put(spaceId, null,
				"{ \"categories\": [], \"detail\": \"" + "가".repeat(301) + "\" }"));
		HttpResponse<String> duplicated = send(put(spaceId, null,
				"{ \"categories\": [\"ETC\", \"ETC\"], \"detail\": null }"));

		assertThat(empty.statusCode()).isEqualTo(400);
		assertThat(reasons(empty)).containsExactlyInAnyOrder("categories: must contain at least 1 item",
				"detail: must be at most 300 characters");
		assertThat(reasons(duplicated)).containsExactly("categories: must not contain duplicates");
	}

	@Test
	void nullCategoryIsRejected() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		HttpResponse<String> response = send(put(spaceId, null, "{ \"categories\": [null], \"detail\": null }"));

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(reasons(response)).containsExactly("categories[0]: must not be null");
	}

	@Test
	void privateSpaceIsNotFound() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace().privateSpace());

		HttpResponse<String> response = send(put(spaceId, null, "{ \"categories\": [\"ETC\"], \"detail\": null }"));

		assertThat(response.statusCode()).isEqualTo(404);
	}

	private java.util.List<String> reasons(HttpResponse<String> response) throws Exception {
		return JSON.readTree(response.body())
				.get("error")
				.get("details")
				.get("fields")
				.valueStream()
				.map(field -> field.get("field").asString() + ": " + field.get("reason").asString())
				.toList();
	}

	private int pendingCount() {
		return this.jdbcTemplate.queryForObject("select count(*) from reinspection_requests where result_id is null",
				Integer.class);
	}

	private HttpRequest.Builder put(UUID spaceId, String cookie, String body) {
		HttpRequest.Builder request = HttpRequest.newBuilder(uri("/api/spaces/" + spaceId + "/my-reinspection"))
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
