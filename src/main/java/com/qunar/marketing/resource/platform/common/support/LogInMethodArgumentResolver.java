package com.qunar.marketing.resource.platform.common.support;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.ucenter.client.UserClient;
import com.qunar.ucenter.model.api.CookieUser;
import com.qunar.ucenter.model.api.UserDetail;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import javax.servlet.http.HttpServletRequest;

/**
 * @author yunhe.wei
 */
public class LogInMethodArgumentResolver implements HandlerMethodArgumentResolver {
	@Override
	public boolean supportsParameter(MethodParameter methodParameter) {
		return methodParameter.hasParameterAnnotation(LogIn.class) && methodParameter.getParameterType()
				.isAssignableFrom(UserDetail.class);
	}

	@Override
	public Object resolveArgument(MethodParameter methodParameter, ModelAndViewContainer modelAndViewContainer,
			NativeWebRequest nativeWebRequest, WebDataBinderFactory webDataBinderFactory) throws Exception {
		HttpServletRequest request = nativeWebRequest.getNativeRequest(HttpServletRequest.class);
		CookieUser user = UserClient.getUser(request);
		LogIn logIn = methodParameter.getParameterAnnotation(LogIn.class);
		if (logIn == null || user != null) {
			return UserClient.queryEncryptUserByName(user.getUserName());
		}
		if (logIn.required()) {
			throw new ServiceException(ErrorEnum.USER_NO_LOGIN.getCode(),ErrorEnum.USER_NO_LOGIN.getMessage());
		}
		return null;
	}
}
