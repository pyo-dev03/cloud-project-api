package com.cloudprojecteam.cloud_project_api;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.SpaceTestData.NewSpace;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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
class BuildingApiTest {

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
	void onlyBuildingsWithPublicSpaceAreReturnedInNameOrder() throws Exception {
		this.spaces.insert(new NewSpace().building(SpaceTestData.ENGINEERING));
		this.spaces.insert(new NewSpace().building(SpaceTestData.FOREIGN_LANGUAGE));
		this.spaces.insert(new NewSpace().building(SpaceTestData.SPORTS).privateSpace());

		HttpResponse<String> response = get("/api/buildings");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.headers().firstValue("Set-Cookie")).isEmpty();
		JsonNode buildings = JSON.readTree(response.body()).get("buildings");
		assertThat(buildings.valueStream().map(building -> building.get("name").asString()).toList())
				.containsExactly("공학관", "외국어대학관");
		assertThat(buildings.get(0).get("floorRange").get("min").asInt()).isEqualTo(-3);
	}

	@Test
	void buildingIsExcludedWhenItsLastPublicSpaceBecomesPrivate() throws Exception {
		var spaceId = this.spaces.insert(new NewSpace().building(SpaceTestData.ENGINEERING));
		this.jdbcTemplate.update("update spaces set is_public = false where id = ?", spaceId);

		JsonNode body = JSON.readTree(get("/api/buildings").body());

		assertThat(body.get("buildings")).isEmpty();
	}

	private HttpResponse<String> get(String path) throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path)).GET().build(),
				HttpResponse.BodyHandlers.ofString(UTF_8));
	}

}
