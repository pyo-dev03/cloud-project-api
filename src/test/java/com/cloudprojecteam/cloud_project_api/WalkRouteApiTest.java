package com.cloudprojecteam.cloud_project_api;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.domain.GeoPoint;
import com.cloudprojecteam.cloud_project_api.domain.WalkRoute;
import com.cloudprojecteam.cloud_project_api.infrastructure.WalkRouteFinder;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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

@Import({ TestcontainersConfiguration.class, WalkRouteApiTest.StubFinderConfiguration.class })
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WalkRouteApiTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private static final String ENGINEERING = "building:" + SpaceTestData.ENGINEERING;

	@LocalServerPort
	private int port;

	@Autowired
	private StubWalkRouteFinder finder;

	@BeforeEach
	void resetFinder() {
		this.finder.route = Optional.empty();
	}

	@Test
	void routeFromExternalServiceIsReturned() throws Exception {
		this.finder.route = Optional.of(new WalkRoute(450, 7,
				List.of(new GeoPoint(37.2467, 127.0803), new GeoPoint(37.2459, 127.0809),
						new GeoPoint(37.2441, 127.0817)),
				false));

		HttpResponse<String> response = get("/api/routes/walk?origin=geo:37.2467,127.0803&destination=" + ENGINEERING);

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.headers().firstValue("Set-Cookie")).isEmpty();
		JsonNode body = JSON.readTree(response.body());
		assertThat(body.get("distanceM").asInt()).isEqualTo(450);
		assertThat(body.get("walkMin").asInt()).isEqualTo(7);
		assertThat(body.get("approximate").asBoolean()).isFalse();
		assertThat(body.get("path").size()).isEqualTo(3);
		assertThat(body.get("path").get(1).get("lat").asDouble()).isEqualTo(37.2459);
		assertThat(this.finder.lastDestination).isEqualTo(new GeoPoint(37.246285, 127.080544));
	}

	@Test
	void straightLineIsReturnedWhenRouteIsNotFound() throws Exception {
		HttpResponse<String> response = get("/api/routes/walk?origin=geo:37.2441,127.0817&destination=" + ENGINEERING);

		assertThat(response.statusCode()).isEqualTo(200);
		JsonNode body = JSON.readTree(response.body());
		int distance = body.get("distanceM").asInt();
		assertThat(body.get("approximate").asBoolean()).isTrue();
		assertThat(distance).isPositive();
		assertThat(body.get("walkMin").asInt()).isEqualTo((int) Math.ceil(distance / 70.0));
		assertThat(body.get("path").size()).isEqualTo(2);
		assertThat(body.get("path").get(0).get("lat").asDouble()).isEqualTo(37.2441);
		assertThat(body.get("path").get(1).get("lng").asDouble()).isEqualTo(127.080544);
	}

	@Test
	void unknownBuildingIsNotFound() throws Exception {
		HttpResponse<String> response = get(
				"/api/routes/walk?origin=" + ENGINEERING + "&destination=building:" + UUID.randomUUID());

		assertThat(response.statusCode()).isEqualTo(404);
		assertThat(response.body()).contains("BUILDING_NOT_FOUND");
	}

	@Test
	void malformedDestinationIsRejected() throws Exception {
		HttpResponse<String> response = get("/api/routes/walk?origin=" + ENGINEERING + "&destination=station:1");

		assertThat(response.statusCode()).isEqualTo(400);
		JsonNode field = JSON.readTree(response.body()).get("error").get("details").get("fields").get(0);
		assertThat(field.get("field").asString()).isEqualTo("destination");
		assertThat(field.get("reason").asString()).isEqualTo("must match building:{uuid} or geo:{lat},{lng}");
	}

	@Test
	void coordinatesOutOfRangeAreRejected() throws Exception {
		HttpResponse<String> response = get("/api/routes/walk?origin=geo:37.2467,181&destination=" + ENGINEERING);

		assertThat(response.statusCode()).isEqualTo(400);
		JsonNode field = JSON.readTree(response.body()).get("error").get("details").get("fields").get(0);
		assertThat(field.get("field").asString()).isEqualTo("origin");
	}

	private HttpResponse<String> get(String path) throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path)).GET().build(),
				HttpResponse.BodyHandlers.ofString(UTF_8));
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class StubFinderConfiguration {

		@Bean
		@Primary
		StubWalkRouteFinder stubWalkRouteFinder() {
			return new StubWalkRouteFinder();
		}

	}

	static class StubWalkRouteFinder implements WalkRouteFinder {

		private Optional<WalkRoute> route = Optional.empty();

		private GeoPoint lastDestination;

		@Override
		public Optional<WalkRoute> find(GeoPoint origin, GeoPoint destination) {
			this.lastDestination = destination;
			return this.route;
		}

	}

}
