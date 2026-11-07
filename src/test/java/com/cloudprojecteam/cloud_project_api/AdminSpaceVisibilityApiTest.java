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
class AdminSpaceVisibilityApiTest {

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
	void privateSpaceIsExcludedFromUserApis() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		HttpResponse<String> response = setVisibility(spaceId, "{ \"isPublic\": false }");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(JSON.readTree(response.body()).get("isPublic").asBoolean()).isFalse();
		assertThat(JSON.readTree(get("/api/buildings").body()).get("buildings")).isEmpty();
		assertThat(get("/api/spaces/" + spaceId).statusCode()).isEqualTo(404);
		JsonNode search = JSON.readTree(
				get("/api/spaces/search?origin=building:" + SpaceTestData.ENGINEERING + "&purpose=SOLO&headcount=1")
					.body());
		assertThat(search.get("total").asInt()).isZero();
	}

	@Test
	void visibilityChangeIsRecordedWithoutUpdatingLastModification() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());
		String before = JSON.readTree(adminGet(spaceId).body()).get("history").get("lastModified").toString();

		setVisibility(spaceId, "{ \"isPublic\": true }");
		HttpResponse<String> response = setVisibility(spaceId, "{ \"isPublic\": true }");

		JsonNode space = JSON.readTree(response.body());
		assertThat(space.get("isPublic").asBoolean()).isTrue();
		assertThat(space.get("history").get("lastModified").toString()).isEqualTo(before);
		assertThat(this.jdbcTemplate.queryForObject(
				"select count(*) from space_activities where space_id = ? and type = 'VISIBILITY_CHANGE'",
				Integer.class, spaceId)).isEqualTo(2);
	}

	@Test
	void missingVisibilityIsRejected() throws Exception {
		UUID spaceId = this.spaces.insert(new NewSpace());

		HttpResponse<String> response = setVisibility(spaceId, "{}");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("\"field\":\"isPublic\"");
	}

	private HttpResponse<String> setVisibility(UUID spaceId, String body) throws Exception {
		return send(HttpRequest.newBuilder(uri("/api/admin/spaces/" + spaceId + "/visibility"))
				.header("Content-Type", "application/json")
				.header("Cookie", adminCookie())
				.PUT(BodyPublishers.ofString(body, UTF_8)));
	}

	private HttpResponse<String> adminGet(UUID spaceId) throws Exception {
		return send(HttpRequest.newBuilder(uri("/api/admin/spaces/" + spaceId)).header("Cookie", adminCookie()).GET());
	}

	private HttpResponse<String> get(String path) throws Exception {
		return send(HttpRequest.newBuilder(uri(path)).GET());
	}

	private String adminCookie() {
		return "khu_admin_sid=" + this.adminSessionCodec.encode("test-admin@example.com");
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

	private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
		return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString(UTF_8));
	}

}
