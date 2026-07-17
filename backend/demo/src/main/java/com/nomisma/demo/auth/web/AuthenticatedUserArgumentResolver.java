package com.nomisma.demo.auth.web;

import com.nomisma.demo.auth.application.MissingAuthenticationException;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

@Component
public class AuthenticatedUserArgumentResolver implements HandlerMethodArgumentResolver {

	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return parameter.hasParameterAnnotation(CurrentAuthenticatedUser.class)
			&& parameter.getParameterType().equals(AuthenticatedUser.class);
	}

	@Override
	public Object resolveArgument(
		MethodParameter parameter,
		ModelAndViewContainer mavContainer,
		NativeWebRequest webRequest,
		WebDataBinderFactory binderFactory
	) {
		HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
		Object authenticatedUser = request == null ? null : request.getAttribute(AuthSessionFilter.AUTHENTICATED_USER_REQUEST_ATTRIBUTE);
		if (authenticatedUser == null) {
			throw new MissingAuthenticationException("Authentication is required to access this resource.");
		}

		return authenticatedUser;
	}
}
