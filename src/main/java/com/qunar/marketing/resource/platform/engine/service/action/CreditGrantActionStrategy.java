package com.qunar.marketing.resource.platform.engine.service.action;

import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CreditGrantDqInvoker;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.service.ingest.Ingestor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.util.CommonUtils.getConfigParam;
import static com.qunar.marketing.resource.platform.common.util.CommonUtils.splitStr;

/**
 * 授信单策略
 */
@Slf4j
@Service(value = "creditGrantAction")
public class CreditGrantActionStrategy extends AbstractActionStrategy {

    @Resource
    private CreditGrantDqInvoker creditGrantDqInvoker;
    @Resource
    private Map<String, Ingestor> ingestorMap;
    private static final String CREDIT_GRANT_DEFAULT_INGESTOR = "creditGrantDefaultIngestor";

    @Override
    public ActionResult doExecute(ActionContext ruleContext) throws Exception {
        String userName = ruleContext.getReqContext().getUserName();
        String businessLinesStr = getConfigParam(ruleContext, ActionConstant.BUSINESS_LINES);
        String performanceNoteBusinessTypesStr = getConfigParam(ruleContext, ActionConstant.PERFORMANCE_NOTE_BUSINESS_TYPES);
        String performanceNoteExecutionStatusesStr = getConfigParam(ruleContext, ActionConstant.PERFORMANCE_NOTE_EXECUTION_STATUSES);
        if (StringUtils.isAnyBlank(businessLinesStr, performanceNoteBusinessTypesStr, performanceNoteExecutionStatusesStr)) {
            log.info("CreditGrantActionStrategy param missing, businessLinesStr={}, performanceNoteBusinessTypesStr={}, performanceNoteExecutionStatusesStr={}, userName={}",
                    businessLinesStr, performanceNoteBusinessTypesStr, performanceNoteExecutionStatusesStr, userName);
            return failResult(FailReasonEnum.PARAM_MISSING);
        }

        //授信单所属业务线；可以配置多个，以英文逗号【,】分隔；例如：train,flight , ####train-火车票、flight-机票
        List<String> businessLines = splitStr(businessLinesStr);
        //履约单商品所属业务线；可以配置多个，以英文逗号【,】分隔；  hotel-酒店
        List<String> performanceNoteBusinessTypes = splitStr(performanceNoteBusinessTypesStr);
        //履约单状态；可以配置多个，以英文逗号【,】分隔；50-待激活、 100-去完成、 150-进行中、 200-去支付、 900-已完成、 950-已支付、 999-已结束、
        List<String> performanceNoteExecutionStatuses = splitStr(performanceNoteExecutionStatusesStr);
        //fromPage 需要展示链接的入口页面，调公共接口生成跳转链接的时候用
        String fromPage = StringUtils.defaultIfBlank(ResourcePropertyConfig.fromPageMap.get(ruleContext.getStrategyConfig().getActivityCode()), "common_mine_popup_window");

        //userName, businessLines, fromPage
        CreditGrantDqInvoker.QueryCreditNoteResponse creditNoteResponse = creditGrantDqInvoker.queryUserLastWaitCompleteCreditNote(userName, businessLines, fromPage);
        if (creditNoteResponse == null) {
            log.info("creditNoteResponse is null, businessLines={}, fromPage={}, userName={}", businessLines, fromPage, userName);
            return failResult(FailReasonEnum.RESULT_EMPTY);
        }

        CreditGrantDqInvoker.PerformanceNoteVO performanceNote = creditNoteResponse.getPerformanceNoteList().stream()
                .filter(performanceNoteVO -> performanceNoteBusinessTypes.isEmpty()
                        || performanceNoteBusinessTypes.contains(performanceNoteVO.getBusinessType()))
                .filter(performanceNoteVO -> performanceNoteExecutionStatuses.isEmpty()
                        || performanceNoteExecutionStatuses.contains(String.valueOf(performanceNoteVO.getExecutionStatus())))
                .findFirst()
                .orElse(null);
        if (performanceNote == null) {
            log.info("performanceNote is null, businessLines={}, fromPage={}, userName={}", businessLines, fromPage, userName);
            return failResult(FailReasonEnum.CREDIT_GRANT_NOT_MATCH);
        }

        PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain = ruleContext.getStrategyConfig();
        String contentConfig = promoteActivityStrategyHistoryDomain.getContentConfig();
        JavaType javaType = JsonUtils.buildCollectionType(List.class, JSONObject.class);
        List<JSONObject> jsonObjectList = JsonUtils.fromJson(contentConfig, javaType);
        JSONObject jsonObject = CollectionUtils.isNotEmpty(jsonObjectList) ? jsonObjectList.get(0) : new JSONObject();
        //获取数据提取器
        JSONObject result = getIngestor(ruleContext).ingestData(creditNoteResponse, jsonObject);
        if (result == null) {
            return failResult(FailReasonEnum.RESULT_FIELDS_MISSING);
        }
        //填充字段
        promoteActivityStrategyHistoryDomain.setContentConfig(JsonUtils.toJson(Lists.newArrayList(result)));
        return successResult();
    }

    private Ingestor<JSONObject, CreditGrantDqInvoker.QueryCreditNoteResponse> getIngestor(ActionContext ruleContext) {
        String activityCode = ruleContext.getStrategyConfig().getActivityCode();
        String ingestorName = StringUtils.defaultIfBlank(ResourcePropertyConfig.ingestorMap.get(activityCode), CREDIT_GRANT_DEFAULT_INGESTOR);
        return CommonUtils.checkNotNull(ingestorMap.get(ingestorName), "ingestor不存在", ingestorName + "_ingestor_not_exist");
    }


}
