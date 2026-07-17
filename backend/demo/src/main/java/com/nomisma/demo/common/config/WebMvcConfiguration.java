package com.nomisma.demo.common.config;

import com.nomisma.demo.auth.web.AuthenticatedUserArgumentResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfiguration implements WebMvcConfigurer {

	private final AuthenticatedUserArgumentResolver authenticatedUserArgumentResolver;

	public WebMvcConfiguration(AuthenticatedUserArgumentResolver authenticatedUserArgumentResolver) {
		this.authenticatedUserArgumentResolver = authenticatedUserArgumentResolver;
	}

	@Override
	public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
		resolvers.add(authenticatedUserArgumentResolver);
	}
}
