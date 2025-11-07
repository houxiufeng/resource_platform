package com.qunar.marketing.resource.platform.manager.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.BaseDataQueryInvoker;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.manager.model.ClientVersionQueryRequest;
import com.qunar.marketing.resource.platform.manager.model.ClientVersionResponse;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Author huihui.yan
 * @Date 2025/1/8
 * @Description
 */
@Slf4j
@Service
@DependsOn("invokerConfig")
public class ClientVersionInvoker extends BaseDataQueryInvoker<List<ClientVersionResponse>, ClientVersionQueryRequest> {
    @QMapConfig(value = "invoker.properties", key = "clientVersionQueryCountLimit", defaultValue = "10")
    private static String clientVersionQueryCountLimit;

    @Override
    public Map<String, String> buildParamToMap(ClientVersionQueryRequest requestParam) throws Exception {
        Map<String, String> param = Maps.newHashMap();
        param.put("pid", requestParam.getPid());
        param.put("platform", requestParam.getPlatform());
        param.put("limit", clientVersionQueryCountLimit);
        return param;
    }

    @Override
    public Map<String, String> buildHead(ClientVersionQueryRequest requestParam) throws Exception {
        Map<String, String> header = Maps.newHashMap();
        header.put("X-System-Token", "mkt_resource_platform:77df79897110951a754dd39de25a4b79");
        header.put("X-Tenant", "qunar");
        return header;
    }

    @Override
    public String buildParamToJson(ClientVersionQueryRequest requestParam) throws Exception {
        return null;
    }

    @Override
    public List<ClientVersionResponse> parseResult(ClientVersionQueryRequest requestParam, String response) throws Exception {
        if (StringUtils.isBlank(response)) {
            QMonitor.recordOne("query_client_version_result_is_null");
            return Collections.emptyList();
        }
        ClientVersionResponseData clientVersionResponseData = JsonUtils.fromJson(response, ClientVersionResponseData.class);
        if (clientVersionResponseData == null) {
            QMonitor.recordOne("parse_client_version_result_error");
            log.error("查询客户端版本接口结果转换错误，requestParam={} , response={}", JsonUtils.toJson(requestParam), response);
            return Collections.emptyList();
        }

        if (clientVersionResponseData.getStatus() != CommonConstant.NUM_ZERO || CollectionUtils.isEmpty(clientVersionResponseData.getData())) {
            QMonitor.recordOne("query_client_version_result_error");
            log.error("查询客户端版本接口发生异常，requestParam={} ,response={}", JsonUtils.toJson(requestParam), response);
            return Collections.emptyList();
        }

        List<ClientVersionResponseInfo> clientVersionList = clientVersionResponseData.getData().stream()
                .filter(s -> s.getApp_release_info() != null)
                .sorted(Comparator.comparing(info -> info.getApp_release_info().getVid(), Comparator.reverseOrder()))
                .collect(Collectors.toList());

        return clientVersionList.stream().map(s -> {
            ClientVersionResponse clientVersionResponse = new ClientVersionResponse();
            AppReleaseInfo appReleaseInfo = s.getApp_release_info();
            //小程序用versionName
            clientVersionResponse.setVid(CommonConstant.APPLET_PLATFORM.equals(requestParam.getPlatform()) ? appReleaseInfo.getVersion_name() : String.valueOf(appReleaseInfo.getVid()));
            clientVersionResponse.setReleaseTime(appReleaseInfo.getRelease_time());
            return clientVersionResponse;
        }).collect(Collectors.toList());
    }

    public List<ClientVersionResponse> queryClientVersion(String pid, String platform) {
        ClientVersionQueryRequest requestParam = new ClientVersionQueryRequest(pid, platform);
        return query(requestParam);
    }


    @Override
    public String getCacheKey(ClientVersionQueryRequest params) {
        return null;
    }

    @Data
    public static class ClientVersionResponseData {
        private int status;

        private String message;

        private List<ClientVersionResponseInfo> data;
    }

    @Data
    public static class ClientVersionResponseInfo {

        private AppReleaseInfo app_release_info;
    }

    @Data
    public static class AppReleaseInfo {
        private long vid;

        private String release_time;

        private String version_name;
    }
}
