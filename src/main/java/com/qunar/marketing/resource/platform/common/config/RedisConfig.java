package com.qunar.marketing.resource.platform.common.config;


import com.qunar.redis.storage.Sedis3;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;


/**
 * redis 配置
 * @author yunhe.wei
 */
@Component
@Slf4j
public class RedisConfig {

    @Bean(name = "resourcePlatformRedis")
    public Sedis3 resourcePlatformRedis(@Value("${redis.resourcePlatform.namespace}") String namespace,
                                    @Value("${redis.resourcePlatform.ciphor}") String ciphor,
                                    @Value("${redis.resourcePlatform.timeout}") int timeout,
                                    @Value("${redis.resourcePlatform.poolCoreSize}") int poolCoreSize,
                                    @Value("${redis.resourcePlatform.poolMaxSize}") int poolMaxSize,
                                    @Value("${redis.resourcePlatform.zkAddr}") String zkAddr){
        return new Sedis3(namespace, ciphor, timeout, poolCoreSize, poolMaxSize, zkAddr);
    }


}
