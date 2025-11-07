package com.qunar.marketing.resource.platform.common.config;

import com.qunar.tss.adapter.provider.AuthServiceProvider;
import com.qunar.tss.adapter.web.filter.RoleAuthenticateInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
* https://wiki.corp.qunar.com/confluence/display/devwiki/Spring+Cloud+Qunar+Dubbo
*/
@Configuration
public class DubboReferenceBeanFactory {
    @Value("${betaTag}")
    private String betaTag;

    @Bean(name = "authServiceProvider")
    public AuthServiceProvider authServiceProvider() {
         AuthServiceProvider p = new AuthServiceProvider();
         p.setBetaTag(betaTag);
         return p;
    }
    @Bean(name = "roleAuthenticateInterceptor")
    public RoleAuthenticateInterceptor roleAuthenticateInterceptor(){
        RoleAuthenticateInterceptor roleAuthenticateInterceptor = new RoleAuthenticateInterceptor();
        return roleAuthenticateInterceptor;
    }
}
