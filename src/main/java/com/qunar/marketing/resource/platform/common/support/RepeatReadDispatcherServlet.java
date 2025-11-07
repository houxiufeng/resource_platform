package com.qunar.marketing.resource.platform.common.support;


import lombok.NonNull;
import org.springframework.web.servlet.DispatcherServlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * @Author huihui.yan
 * @Date 2024/11/6
 * @Description
 */
public class RepeatReadDispatcherServlet extends DispatcherServlet {

    private static final long serialVersionUID = -2259849199982705319L;


    /**
     * 包装成我们自定义的request
     *
     * @param request  请求request
     * @param response 请求response
     * @throws Exception 异常
     */
    @Override
    protected void doDispatch(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response) throws Exception {
        super.doDispatch(new RepeatReadHttpServletRequestWrapper(request), response);
    }


}
