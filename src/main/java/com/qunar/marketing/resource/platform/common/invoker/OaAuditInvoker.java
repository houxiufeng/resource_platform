package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.http.BaseResult;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.AuditStatusEnum;
import com.qunar.marketing.resource.platform.common.model.AuditParam;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Map;

/**
 * oa 相关接入 发起流程 查询流程
 * 定时任务定时更新数据库的审核状态；
 *
 * @author yunhe.wei
 */
@Slf4j
@Component
public class OaAuditInvoker {

    @QMapConfig(value = "invoker.properties", key = "startFlowOrderUrl", defaultValue = "https://superoa.beta.qunar.com/fromExternal/startFlowOrder")
    private static String startFlowOrderUrl;

    @QMapConfig(value = "invoker.properties", key = "startFlowOrderTimeOut", defaultValue = "10000")
    private static long startFlowOrderTimeOut;

    @QMapConfig(value = "invoker.properties", key = "getFlowOrderStatusUrl", defaultValue = "https://superoa.beta.qunar.com/fromExternal/getFlowOrderMassage")
    private static String getFlowOrderStatusUrl;

    @QMapConfig(value = "invoker.properties", key = "getFlowOrderStatusTimeOut", defaultValue = "2000")
    private static long getFlowOrderStatusTimeOut;

    @QMapConfig(value = "invoker.properties", key = "revokeFlowOrderUrl", defaultValue = "https://superoa.beta.qunar.com/fromExternal/revokeFlowOrder")
    private static String revokeFlowOrderUrl;

    @QMapConfig(value = "invoker.properties", key = "revokeFlowOrderTimeout", defaultValue = "2000")
    private static long revokeFlowOrderTimeout;

    /**
     * 创建流程
     * 返回流水号
     * {
     * "status": 0,
     * "message": "成功",
     * "data": {
     * "flowId": "8addccf28b2dae52018bc86595f5093c"
     * }
     * }
     */
    public String startFlowOrder(AuditParam auditParam) {
        try {
            if (auditParam == null) {
                return null;
            }
            String result = AsyncHttpUtil.syncPostForJson(startFlowOrderUrl, JsonUtils.toJson(auditParam), OaTokenInvoker.getResourceAuditOaHeader(), "start_flow_order", startFlowOrderTimeOut);
            FlowOrderResult flowOrderResult = JsonUtils.fromJson(result, FlowOrderResult.class);
            if (flowOrderResult == null || flowOrderResult.getStatus() != 0 || flowOrderResult.getData() == null) {
                return null;
            }
            return flowOrderResult.getData().getFlowId();
        } catch (Exception e) {
            QMonitor.recordOne("start_flow_order_error");
            log.error("创建审核流程失败：auditParam：{}", JsonUtils.toJson(auditParam), e);
        }
        return null;
    }

    /**
     * 查询流程状态
     */
    public AuditStatusEnum getFlowOrderStatus(String flowId) {
        try {
            Map<String, String> map = Maps.newHashMap();
            map.put("appCode", "mkt_user_operation");
            map.put("flowId", flowId);
            String result = AsyncHttpUtil.syncPostForJson(getFlowOrderStatusUrl, JsonUtils.toJson(map), OaTokenInvoker.getResourceAuditOaHeader(), "get_flow_order_status", getFlowOrderStatusTimeOut);
            FlowOrderResult flowOrderResult = JsonUtils.fromJson(result, FlowOrderResult.class);
            if (flowOrderResult == null || flowOrderResult.getStatus() != 0 || flowOrderResult.getData() == null) {
                return null;
            }
            return AuditStatusEnum.ofValue(flowOrderResult.getData().getStatus());
        } catch (Exception e) {
            QMonitor.recordOne("start_flow_order_error");
            log.error("创建审核流程失败：flowId：{}", flowId, e);
        }
        return null;
    }

    /**
     * 撤销审核
     * @param qtName qt名
     * @param flowId OA流水号
     * @return       true:撤销成功
     */
    public boolean revokeFlowOrder(String qtName, String flowId) {
        try {
            Map<String, String> map = Maps.newHashMap();
            map.put("appCode", "mkt_user_operation");
            map.put("currentUserId", qtName);
            map.put("reason", "撤销审核");
            map.put("flowId", flowId);
            Map<String, String> header = OaTokenInvoker.getResourceAuditOaHeader();
            String resp = AsyncHttpUtil.syncPostForJson(revokeFlowOrderUrl, JsonUtils.toJson(map), header, "revoke_flow_order", revokeFlowOrderTimeout);
            BaseResult baseResult = JsonUtils.fromJson(resp, BaseResult.class);
            if (baseResult == null) {
                log.error("revoke_flow_order_resp_parse_error, flowId:{}", flowId);
                QMonitor.recordOne("revoke_flow_order_resp_parse_error");
                return false;
            }
            return baseResult.getStatus() == 0;
        } catch (Exception e) {
            log.error("revoke_flow_order_error, flowId:{}", flowId, e);
            QMonitor.recordOne("revoke_flow_order_error");
        }
        return false;
    }

    @Data
    public static class FlowOrderResult {
        private int status;
        private String message;
        private FlowOrderData data;
    }

    @Data
    public static class FlowOrderData {
        private String flowId;
        private int status;
    }
}
