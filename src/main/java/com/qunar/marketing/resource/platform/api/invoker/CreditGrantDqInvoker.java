package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 查询授信单
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class CreditGrantDqInvoker extends BaseDataQueryInvoker<CreditGrantDqInvoker.QueryCreditNoteResponse, Map<String, Object>> {

    private static final String USERNAME = "userName";
    private static final String BUSINESS_LINES = "businessLines";
    private static final String FORBID_FETCH_NEWEST_PRODUCT_INFO = "forbidFetchNewestProductInfo";
    private static final String FROM_PAGE = "fromPage";

    @Override
    public Map<String, String> buildParamToMap(Map<String, Object> params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, Object> params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public QueryCreditNoteResponse parseResult(Map<String, Object> params, String response) throws Exception {
        QueryCreditNoteResponse memberSysPopResponse = JsonUtils.fromJson(response, QueryCreditNoteResponse.class);
        if (memberSysPopResponse == null || memberSysPopResponse.getStatus() != 0) {
            return null;
        }
        return memberSysPopResponse;
    }

    @Override
    public String getCacheKey(Map<String, Object> params) {
        return String.format("%s_%s_%s", params.get(USERNAME), params.get(FROM_PAGE), params.get(BUSINESS_LINES));
    }

    public QueryCreditNoteResponse queryUserLastWaitCompleteCreditNote(String userName, List<String> businessLines, String fromPage) {
        if (StringUtils.isAnyBlank(userName, fromPage) || CollectionUtils.isEmpty(businessLines)) {
            log.error("queryUserLastWaitCompleteCreditNote_param_check_fail, userName:{}, fromPage:{}, businessLines:{}", userName, fromPage, businessLines);
            QMonitor.recordOne("queryUserLastWaitCompleteCreditNote_param_check_fail");
            return null;
        }
        Map<String, Object> param = Maps.newHashMap();
        param.put(USERNAME, userName);
        param.put(BUSINESS_LINES, businessLines);
        param.put(FORBID_FETCH_NEWEST_PRODUCT_INFO, true);
        param.put(FROM_PAGE, fromPage);
        return query(param);
    }

    @Data
    public static class QueryCreditNoteResponse {
        private int status;
        private String message;
        //业务线
        private String businessLine;
        private List<PerformanceNoteVO> performanceNoteList;
    }

    @Data
    public static class PerformanceNoteVO {
        //商户类型
        private String businessType;
        //履约单的执行状态（任务的执行状态）
        private Integer executionStatus;
        //授信额度展示值
        private String creditLimitShow;
        //到期日
        private Date dueDate;
        private CreditProductDescVO descVO;
    }

    @Data
    public static class CreditProductDescVO {
        //点击跳转的地址
        private String jumpUrl;
    }
}
