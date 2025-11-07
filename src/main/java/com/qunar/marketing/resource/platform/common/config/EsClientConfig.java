package com.qunar.marketing.resource.platform.common.config;

import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.impl.nio.reactor.IOReactorConfig;
import org.elasticsearch.client.Node;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.List;

/**
 * @author ziliang.cao
 * @Desc 资源位ES客户端初始化配置
 */
@Component
@Slf4j
public class EsClientConfig {

    @Value("${es.client.host}")
    private String host;
    @Value("${es.client.username}")
    private String userName;
    @Value("${es.client.password}")
    private String password;

    @QMapConfig(value = "position.properties", key = "es_client_keep_alive_duration", defaultValue = "60000")
    private static long keepAliveDuration;
    @QMapConfig(value = "position.properties", key = "es_client_socket_timeout", defaultValue = "2000")
    private static int socketTimeout;
    @QMapConfig(value = "position.properties", key = "es_client_connect_timeout", defaultValue = "2000")
    private static int connectTimeout;
    @QMapConfig(value = "position.properties", key = "es_client_connection_request_timeout", defaultValue = "2000")
    private static int connectionRequestTimeout;
    @QMapConfig(value = "position.properties", key = "es_client_io_reactor_so_timeout", defaultValue = "2000")
    private static int ioReactorSoTimeout;
    @QMapConfig(value = "position.properties", key = "es_client_io_reactor_connect_timeout", defaultValue = "2000")
    private static int ioReactorConnectTimeout;
    @QMapConfig(value = "position.properties", key = "es_client_max_conn_total", defaultValue = "30")
    private static int maxConnTotal;
    @QMapConfig(value = "position.properties", key = "es_client_max_conn_per_route", defaultValue = "20")
    private static int maxConnPerRoute;

    @Bean(name = "restHighLevelClient")
    public RestHighLevelClient getRestHighLevelClient() {
        String[] hosts = host.split(",");
        List<HttpHost> httpHostList = Lists.newArrayList();
        for (String host : hosts) {
            try {
                httpHostList.add(HttpHost.create(host));
            } catch (Exception e) {
                QMonitor.recordOne("es_rest_client_host_error");
                log.error("es rest client host error, host: {}", host, e);
            }
        }
        HttpHost[] httpHostArray = httpHostList.toArray(new HttpHost[0]);

        final CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
        credentialsProvider.setCredentials(AuthScope.ANY, new UsernamePasswordCredentials(userName, password));

        return new RestHighLevelClient(
                RestClient.builder(httpHostArray)
                        .setHttpClientConfigCallback(httpClientBuilder -> httpClientBuilder
                                .setDefaultCredentialsProvider(credentialsProvider)
                                .setDefaultIOReactorConfig(IOReactorConfig.custom().setSoKeepAlive(true).setSoTimeout(ioReactorSoTimeout).setConnectTimeout(ioReactorConnectTimeout).build())
                                .setKeepAliveStrategy((response, context) -> keepAliveDuration)
                                .setMaxConnTotal(maxConnTotal)
                                .setMaxConnPerRoute(maxConnPerRoute))
                        .setRequestConfigCallback(requestConfigBuilder -> requestConfigBuilder
                                .setSocketTimeout(socketTimeout)
                                .setConnectTimeout(connectTimeout)
                                .setConnectionRequestTimeout(connectionRequestTimeout))
                        .setFailureListener(new RestClient.FailureListener() {
                            @Override
                            public void onFailure(Node node) {
                                QMonitor.recordOne("es_rest_client_request_error");
                                log.error("es rest client request error, host: {}", node.getHost());
                            }
                        })
        );
    }
}
