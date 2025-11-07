package com.qunar.marketing.resource.platform.common.config;

import com.qunar.marketing.resource.platform.common.support.LogInMethodArgumentResolver;
import com.qunar.marketing.resource.platform.common.support.RepeatReadDispatcherServlet;
import com.qunar.marketing.resource.platform.common.support.ResourceInterceptor;
import com.qunar.tss.adapter.web.filter.RoleAuthenticateInterceptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.web.servlet.DispatcherServletAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;
import java.util.List;

@Configuration
@EnableWebMvc
public class WebUserOperationConfig implements WebMvcConfigurer {

    @Resource
    private RoleAuthenticateInterceptor roleAuthenticateInterceptor;

    @Resource
    private ResourceInterceptor resourceInterceptor;


    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(roleAuthenticateInterceptor).addPathPatterns("/manual/audit/**");
        registry.addInterceptor(resourceInterceptor).addPathPatterns("/api/doAppDelivery/", "/api/resource/**");
    }


    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**").addResourceLocations("/");
    }


    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> argumentResolvers) {
        argumentResolvers.add(new LogInMethodArgumentResolver());
        argumentResolvers.add(new MoFangUserHandlerMethodArgumentResolver());
    }


    @Bean
    @Qualifier(DispatcherServletAutoConfiguration.DEFAULT_DISPATCHER_SERVLET_BEAN_NAME)
    public DispatcherServlet dispatcherServlet() {
        return new RepeatReadDispatcherServlet();
    }


}
