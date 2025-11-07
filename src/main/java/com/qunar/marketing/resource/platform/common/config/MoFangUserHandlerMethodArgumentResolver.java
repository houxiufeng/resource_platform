package com.qunar.marketing.resource.platform.common.config;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.model.MoFangUser;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import java.util.Set;

/**
 * @author :jialiang.lan
 * @date : 2023/10/8
 * @description :
 */
@Component
@Slf4j
public class MoFangUserHandlerMethodArgumentResolver implements HandlerMethodArgumentResolver {

    @QMapConfig(value = "system-config.properties", key = "mofang_rockToken_secretKey", defaultValue = "TLzUNOnrM86XQA7ATLzUNOnrM86XQA7A")
    private static String secretKey;

    @QMapConfig(value = "resource.properties", key = "mofang_white_list", defaultValue = "")
    private static Set<String> moFangUriWhiteList;

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().isAssignableFrom(MoFangUser.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer, NativeWebRequest webRequest, WebDataBinderFactory binderFactory) throws Exception {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request == null) {
            throw new ServiceException(ErrorEnum.SYSTEM_ERROR.getCode(),ErrorEnum.SYSTEM_ERROR.getMessage());
        }
        //获取cookie
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            throw new ServiceException(ErrorEnum.USER_NO_LOGIN.getCode(),ErrorEnum.USER_NO_LOGIN.getMessage());
        }
        String userId = null;
        for (Cookie cookie : cookies) {
            if (StringUtils.equals(cookie.getName(), "userId")) {
                userId = cookie.getValue();
                break;
            }
        }
        if (StringUtils.isBlank(userId) && !moFangUriWhiteList.contains(request.getRequestURI())) {
            throw new ServiceException(ErrorEnum.USER_NO_LOGIN.getCode(),ErrorEnum.USER_NO_LOGIN.getMessage());
        }
        return new MoFangUser(userId);
    }

}
