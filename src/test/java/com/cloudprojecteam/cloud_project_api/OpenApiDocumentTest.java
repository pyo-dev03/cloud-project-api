package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.parser.OpenAPIParser;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class OpenApiDocumentTest {

	private static final String DOCUMENT_PATH = "openapi/openapi.yaml";

	private static final Set<String> EXPECTED_PATHS = Set.of(
			"/api/buildings",
			"/api/spaces/search",
			"/api/spaces/{spaceId}",
			"/api/spaces/{spaceId}/my-review",
			"/api/spaces/{spaceId}/my-reinspection",
			"/api/routes/walk",
			"/api/admin/auth/google",
			"/api/admin/auth/logout",
			"/api/admin/me",
			"/api/admin/buildings",
			"/api/admin/spaces",
			"/api/admin/spaces/{spaceId}",
			"/api/admin/spaces/{spaceId}/location",
			"/api/admin/spaces/{spaceId}/photos",
			"/api/admin/spaces/{spaceId}/rules",
			"/api/admin/spaces/{spaceId}/facilities",
			"/api/admin/spaces/{spaceId}/impressions",
			"/api/admin/spaces/{spaceId}/visibility",
			"/api/admin/photos",
			"/api/admin/spaces/{spaceId}/reinspections/resolve",
			"/api/admin/admins");

	private static final int EXPECTED_OPERATION_COUNT = 23;

	@Test
	void documentIsValid() throws IOException {
		SwaggerParseResult result = parse(true);

		assertThat(result.getMessages()).isEmpty();
		assertThat(result.getOpenAPI()).isNotNull();
	}

	@Test
	void documentDeclaresEveryPathAndOperation() throws IOException {
		OpenAPI openApi = parse(true).getOpenAPI();

		assertThat(openApi.getPaths().keySet()).isEqualTo(EXPECTED_PATHS);

		List<String> operationIds = new ArrayList<>();
		for (PathItem pathItem : openApi.getPaths().values()) {
			for (Operation operation : pathItem.readOperations()) {
				assertThat(operation.getOperationId()).isNotBlank();
				operationIds.add(operation.getOperationId());
			}
		}

		assertThat(operationIds).hasSize(EXPECTED_OPERATION_COUNT).doesNotHaveDuplicates();
	}

	@Test
	void requestBodySchemasUseInputSuffix() throws IOException {
		OpenAPI openApi = parse(false).getOpenAPI();

		List<String> references = new ArrayList<>();
		for (PathItem pathItem : openApi.getPaths().values()) {
			for (Operation operation : pathItem.readOperations()) {
				if (operation.getRequestBody() == null) {
					continue;
				}
				for (MediaType mediaType : operation.getRequestBody().getContent().values()) {
					references.add(mediaType.getSchema().get$ref());
				}
			}
		}

		assertThat(references).isNotEmpty().allSatisfy(reference -> assertThat(reference).endsWith("Input"));
	}

	private SwaggerParseResult parse(boolean resolve) throws IOException {
		ParseOptions options = new ParseOptions();
		options.setResolve(resolve);

		String location = new ClassPathResource(DOCUMENT_PATH).getURL().toString();
		return new OpenAPIParser().readLocation(location, null, options);
	}

}
