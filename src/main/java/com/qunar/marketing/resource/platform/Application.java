package com.qunar.marketing.resource.platform;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.context.annotation.PropertySource;

/**
 * @author yunhe.wei
 */
@SpringBootApplication
@EnableDubbo(scanBasePackages = "com.qunar.marketing.resource.platform")
@PropertySource({
        "classpath:dubbo.properties",
        "classpath:mysql.properties",
        "classpath:qmq-producer.properties",
        "classpath:qmq-consumer.properties",
        "classpath:redis.properties",
        "classpath:invoker.properties",
        "classpath:redis.properties",
        "classpath:elastic-search.properties"})
public class Application extends SpringBootServletInitializer {
}
