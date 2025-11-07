package com.qunar.marketing.resource.platform.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import qunar.tc.qmq.producer.MessageProducerProvider;

/**
 * @Author huihui.yan
 * @Date 2023/8/23
 * @Description
 */
@Component
public class CommonBeanConfig {

    @Bean
    public MessageProducerProvider messageProducerProvider() {
        return new MessageProducerProvider();
    }

}
