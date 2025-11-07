package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author yunhe.wei
 */
@Component
@Slf4j
public class QtUserInvoker {

    @Value("${QT_USER_INFO_URL}")
    private String qtUserInfoUrl;

    @QMapConfig(value = "invoker.properties", key = "qtUserInfoTimeOut", defaultValue = "1000")
    private static long qtUserInfoTimeOut;

    /**
     * 根據用戶信息模糊查詢賬號信息
     */
    public List<String> qtUserInfo(String qtUserName) {
        try {
            if (StringUtils.isBlank(qtUserName)) {
                return null;
            }
            Map<String, String> param = Maps.newHashMap();
            param.put("require", "empl_info");
            param.put("rtx_id", qtUserName);
            String result = AsyncHttpUtil.syncGet(AsyncHttpUtil.getUrlAppendParams(qtUserInfoUrl, param), OaTokenInvoker.getResourceAuditOaHeader(), "qt_user_info", qtUserInfoTimeOut);
            QtUserInfo qtUserInfo = JsonUtils.fromJson(result, QtUserInfo.class);
            if (qtUserInfo == null || qtUserInfo.getStatus_id() != 0 || CollectionUtils.isEmpty(qtUserInfo.getData())) {
                return null;
            }
            return qtUserInfo.getData().stream().map(QtUserInfoData::getRtx_id).collect(Collectors.toList());
        } catch (Exception e) {
            QMonitor.recordOne("qt_user_info_error");
            log.error("qt_user_info_error：qtUserName：{}", qtUserName);
        }
        return null;
    }

    @Data
    public static class QtUserInfo {

        private int status_id;
        private String status;
        private String msg;
        private List<QtUserInfoData> data;
    }

    @Data
    public static class QtUserInfoData {
        private String rtx_id;
    }

}
