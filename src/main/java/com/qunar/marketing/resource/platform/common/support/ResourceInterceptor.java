package com.qunar.marketing.resource.platform.common.support;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.market.util.SentinelUtil;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.CommonRequestContext;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Objects;

/**
 * @Author huihui.yan
 * @Date 2024/10/31
 * @Description 资源位系统鉴权拦截器
 */
@Slf4j
@Component
public class ResourceInterceptor implements HandlerInterceptor {

    private static final String DELIMITER = "/api";

    @Resource
    private RedisManager redisManager;


    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) throws Exception {
        QMonitor.recordOne("resource_interceptor_req_total");

        // 获取请求body
        byte[] bodyBytes = StreamUtils.copyToByteArray(request.getInputStream());
        String reqBody = new String(bodyBytes, request.getCharacterEncoding());

        // 通用参数为空
        CommonRequestContext commonRequestContext = JsonUtils.fromJson(reqBody, CommonRequestContext.class);
        if (Objects.isNull(commonRequestContext)) {
            QMonitor.recordOne("resource_interceptor_req_body_parse_error");
            throw new ServiceException(ErrorEnum.PARAM_ERROR.getCode(), ErrorEnum.PARAM_ERROR.getMessage());
        }

        // resourceCode为空
        String resourcePosCode = commonRequestContext.getResourcePosCode();
        if (StringUtils.isEmpty(resourcePosCode)) {
            QMonitor.recordOne("resource_interceptor_req_pos_code_empty");
            throw new ServiceException(ErrorEnum.PARAM_VALID_ERROR.getCode(), ErrorEnum.PARAM_VALID_ERROR.getMessage());
        }

        // sentinel限流拦截
        String urlPath = getUrlPath(request);
        if (StringUtils.isNotEmpty(urlPath)) {
            SentinelUtil.checkQps(urlPath + resourcePosCode);
        }

        // resourceCode不存在
        if (!redisManager.exists(ResourcePositionService.getPosCacheKey(resourcePosCode))) {
            QMonitor.recordOne("resource_interceptor_req_pos_code_not_exist");
            throw new ServiceException(ErrorEnum.RESOURCE_NOT_EXIST.getCode(), ErrorEnum.RESOURCE_NOT_EXIST.getMessage());
        }

        // 放行，不拦截
        QMonitor.recordOne("resource_interceptor_req_pos_code_pass", ImmutableMap.of("posCode", resourcePosCode));
        return true;
    }


    /**
     * 获取请求路径
     *
     * @param request
     * @return
     */
    private String getUrlPath(HttpServletRequest request) {
        StringBuffer requestUrl = request.getRequestURL();
        if (StringUtils.isBlank(requestUrl)) {
            return null;
        }
        int index = requestUrl.indexOf(DELIMITER);
        if (index == -1) {
            return null;
        }
        return requestUrl.substring(index) + "/";
    }


}
