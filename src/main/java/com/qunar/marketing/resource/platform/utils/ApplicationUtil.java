package com.qunar.marketing.resource.platform.utils;

import org.springframework.context.ConfigurableApplicationContext;

public class ApplicationUtil {

    public static ConfigurableApplicationContext configurableApplicationContext;

    public static final <T> T getBean(Class<T> type) {
        return configurableApplicationContext.getBean(type);
    }

}
