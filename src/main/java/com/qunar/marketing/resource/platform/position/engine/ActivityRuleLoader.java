package com.qunar.marketing.resource.platform.position.engine;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ActivityRuleLoader implements InitializingBean {

    @Autowired
    private GobrsFacade gobrsFacade;
    @Override
    public void afterPropertiesSet() throws Exception {
        //加载所有的可用活动信息到内存中
//        gobrsFacade.loadAllAvailableActivityRules();
    }
}
