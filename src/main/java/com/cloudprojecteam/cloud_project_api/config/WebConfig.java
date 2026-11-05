package com.cloudprojecteam.cloud_project_api.config;

import com.cloudprojecteam.cloud_project_api.common.AuthenticatedAdminArgumentResolver;
import com.cloudprojecteam.cloud_project_api.common.DeviceSessionArgumentResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final DeviceSessionArgumentResolver deviceSessionArgumentResolver;

	private final AuthenticatedAdminArgumentResolver authenticatedAdminArgumentResolver;

	WebConfig(DeviceSessionArgumentResolver deviceSessionArgumentResolver,
			AuthenticatedAdminArgumentResolver authenticatedAdminArgumentResolver) {
		this.deviceSessionArgumentResolver = deviceSessionArgumentResolver;
		this.authenticatedAdminArgumentResolver = authenticatedAdminArgumentResolver;
	}

	@Override
	public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
		resolvers.add(this.deviceSessionArgumentResolver);
		resolvers.add(this.authenticatedAdminArgumentResolver);
	}

}
