package com.qunar.marketing.resource.platform.common.config;

import com.qunar.market.fifter.LogAndMonitorFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.CharacterEncodingFilter;

import javax.servlet.DispatcherType;
import java.util.EnumSet;

/**
 * @author yunhe.wei
 */
@Configuration
public class FilterConfig {

    @Bean
    public FilterRegistrationBean<LogAndMonitorFilter> logAndMonitorFilter() {
        FilterRegistrationBean<LogAndMonitorFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new LogAndMonitorFilter());
        registration.setName("logAndMonitorFilter");
        registration.addUrlPatterns("/*");
        registration.setDispatcherTypes(EnumSet.of(DispatcherType.REQUEST));
        return registration;
    }

    @Bean
    public FilterRegistrationBean<CharacterEncodingFilter> encodingFilter() {
        FilterRegistrationBean<CharacterEncodingFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new CharacterEncodingFilter("UTF-8", true));
        registration.setName("encodingFilter");
        registration.addUrlPatterns("/*");
        registration.setDispatcherTypes(EnumSet.of(DispatcherType.REQUEST, DispatcherType.FORWARD, DispatcherType.INCLUDE));
        return registration;
    }
}
