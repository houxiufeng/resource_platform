package com.qunar.marketing.resource.platform.common.config;

import com.amazonaws.ClientConfiguration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.PropertySource;
import org.springframework.stereotype.Component;
import qunar.tc.oss.*;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.PostConstruct;

/**
 * @Author zhongyu.an
 * @Date 2023/10/27 14:05
 * @Desc oss 配置类
 */
@Slf4j
@Component
@PropertySource("classpath:oss.properties")
public class OssConfiguration {
    @Value("${oss.env}")
    private String env;
    @Value("${oss.account}")
    private String account;
    @Value("${oss.endpoint}")
    private String endpoint;
    @Value("${oss.accessKey}")
    private String accessKey;
    @Value("${oss.secretKey}")
    private String secretKey;

    @QMapConfig(value = "system-config.properties", key = "oss.client.connection.timeout", defaultValue = "5000")
    public static volatile int connectionTimeout;
    @QMapConfig(value = "system-config.properties", key = "oss.client.socket.timeout", defaultValue = "5000")
    public static volatile int socketTimeout;
    @QMapConfig(value = "system-config.properties", key = "oss.client.request.timeout", defaultValue = "120000")
    public static volatile int requestTimeout;
    @QMapConfig(value = "system-config.properties", key = "oss.client.client.execution.timeout", defaultValue = "120000")
    public static volatile int clientExecutionTimeout;

    private static OSSClient ossClient;

    public static OSSClient getClient() {
        return ossClient;
    }

    @PostConstruct
    private void init() {
        log.info("oss client init, env {}, account {}, endpoint {}", env, account, endpoint);
        ClientConfiguration clientConfiguration = new ClientConfiguration();
        clientConfiguration.setConnectionTimeout(connectionTimeout);
        clientConfiguration.setSocketTimeout(socketTimeout);
        clientConfiguration.setRequestTimeout(requestTimeout);
        clientConfiguration.setClientExecutionTimeout(clientExecutionTimeout);
        ossClient = OSSClientBuilder.create()
                .withEnv(Env.PROD.getDesc().equals(env) ? Env.PROD : Env.BETA)
                .withAccount(account)
                .withEndpoint(endpoint)
                .withBasicCredentials(accessKey, secretKey)
                .withConfiguration(clientConfiguration)
                .withBucketSuffixGenerator(new NumberBucketSuffixGenerator())
                .withMonitor(new NoopMonitor())
                .build();
    }
}
