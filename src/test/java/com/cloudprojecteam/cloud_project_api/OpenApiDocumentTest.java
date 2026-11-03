package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import io.swagger.parser.OpenAPIParser;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class OpenApiDocumentTest {

	private static final String DOCUMENT_PATH = "openapi/openapi.yaml";

	@Test
	void documentIsValid() throws IOException {
		ParseOptions options = new ParseOptions();
		options.setResolve(true);

		String location = new ClassPathResource(DOCUMENT_PATH).getURL().toString();
		SwaggerParseResult result = new OpenAPIParser().readLocation(location, null, options);

		assertThat(result.getMessages()).isEmpty();
		assertThat(result.getOpenAPI()).isNotNull();
	}

}
