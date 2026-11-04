package com.cloudprojecteam.cloud_project_api.config;

import com.cloudprojecteam.cloud_project_api.common.DeviceSessionArgumentResolver;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(SessionProperties.class)
public class WebConfig implements WebMvcConfigurer {

	private final DeviceSessionArgumentResolver deviceSessionArgumentResolver;

	WebConfig(DeviceSessionArgumentResolver deviceSessionArgumentResolver) {
		this.deviceSessionArgumentResolver = deviceSessionArgumentResolver;
	}

	@Override
	public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
		resolvers.add(deviceSessionArgumentResolver);
	}

}
