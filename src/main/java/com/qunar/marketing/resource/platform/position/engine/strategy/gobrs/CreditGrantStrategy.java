package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.JavaType;
import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CreditGrantDqInvoker;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.service.ingest.Ingestor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.util.CommonUtils.splitStr;

/**
 * 授信单策略
 */
@Slf4j
@Task(value = "creditGrant")
@StrategyInfo(name = "授信单", code = "creditGrant", desc = "授信单策略")
public class CreditGrantStrategy extends AbstractPositionStrategy {

    private static final String CREDIT_GRANT = "creditGrant";

    private static final String BUSINESS_LINES = "businessLines";

    private static final String PERFORMANCE_NOTE_BUSINESS_TYPES = "performanceNoteBusinessTypes";

    private static final String PERFORMANCE_NOTE_EXECUTION_STATUSES = "performanceNoteExecutionStatuses";

    private static final String CREDIT_GRANT_DEFAULT_INGESTOR = "creditGrantDefaultIngestor";

    @Resource
    private CreditGrantDqInvoker creditGrantDqInvoker;
    @Resource
    private Map<String, Ingestor> ingestorMap;

    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取策略配置
        Map<Object, StrategyInstanceConfig> taskConfig = strategyContext.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        if (StringUtils.isAnyBlank(conditionConfig.getValue1(), conditionConfig.getValue2(), conditionConfig.getValue3())) {
            return failed(strategyContext, conditionConfig, "");
        }
        //授信单所属业务线；可以配置多个，以英文逗号【,】分隔；例如：train,flight , ####train-火车票、flight-机票
        List<String> businessLines = splitStr(conditionConfig.getValue1());
        //履约单商品所属业务线；可以配置多个，以英文逗号【,】分隔；  hotel-酒店
        List<String> performanceNoteBusinessTypes = splitStr(conditionConfig.getValue2());
        //履约单状态；可以配置多个，以英文逗号【,】分隔；50-待激活、 100-去完成、 150-进行中、 200-去支付、 900-已完成、 950-已支付、 999-已结束、
        List<String> performanceNoteExecutionStatuses = splitStr(conditionConfig.getValue3());
        //fromPage 需要展示链接的入口页面，调公共接口生成跳转链接的时候用
        String fromPage = StringUtils.defaultIfBlank(ResourcePropertyConfig.fromPageMap.get(strategyContext.getConfigInfo().getPromoteActivityHistoryDomain().getCode()), "common_mine_popup_window");

        JSONObject result = getContent(strategyContext, strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain().getContentConfig(),
                businessLines, fromPage, performanceNoteBusinessTypes, performanceNoteExecutionStatuses);
        if (result == null) {
            return failed(strategyContext, conditionConfig, fromPage);
        }
        //填充字段
        strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain().setContentConfig(JsonUtils.toJson(Lists.newArrayList(result)));

        return createSuccessResult(strategyContext, String.format("businessLines=%s, performanceNoteBusinessTypes=%s, performanceNoteExecutionStatuses=%s, fromPage=%s,",
                conditionConfig.getValue1(), conditionConfig.getValue2(), conditionConfig.getValue3(), fromPage));
    }

    public JSONObject getContent(PositionStrategyContext strategyContext, String contentConfig, List<String> businessLines, String fromPage, List<String> performanceNoteBusinessTypes, List<String> performanceNoteExecutionStatuses) {
        //userName, businessLines, fromPage
        CreditGrantDqInvoker.QueryCreditNoteResponse creditNoteResponse = creditGrantDqInvoker.queryUserLastWaitCompleteCreditNote(strategyContext.getUserRequestContext().getUserName(), businessLines, fromPage);
        if (creditNoteResponse == null) {
            return null;
        }

        CreditGrantDqInvoker.PerformanceNoteVO performanceNote = creditNoteResponse.getPerformanceNoteList().stream()
                .filter(performanceNoteVO -> performanceNoteBusinessTypes.isEmpty()
                        || performanceNoteBusinessTypes.contains(performanceNoteVO.getBusinessType()))
                .filter(performanceNoteVO -> performanceNoteExecutionStatuses.isEmpty()
                        || performanceNoteExecutionStatuses.contains(String.valueOf(performanceNoteVO.getExecutionStatus())))
                .findFirst()
                .orElse(null);
        if (performanceNote == null) {
            return null;
        }

        JavaType javaType = JsonUtils.buildCollectionType(List.class, JSONObject.class);
        List<JSONObject> jsonObjectList = JsonUtils.fromJson(contentConfig, javaType);
        JSONObject jsonObject = CollectionUtils.isNotEmpty(jsonObjectList) ? jsonObjectList.get(0) : new JSONObject();
        //获取数据提取器
        return getIngestor(strategyContext).ingestData(creditNoteResponse, jsonObject);
    }

    private Ingestor<JSONObject, CreditGrantDqInvoker.QueryCreditNoteResponse> getIngestor(PositionStrategyContext strategyContext) {
        String activityCode = strategyContext.getConfigInfo().getPromoteActivityHistoryDomain().getCode();
        String ingestorName = StringUtils.defaultIfBlank(ResourcePropertyConfig.ingestorMap.get(activityCode), CREDIT_GRANT_DEFAULT_INGESTOR);
        return CommonUtils.checkNotNull(ingestorMap.get(ingestorName), "ingestor不存在", ingestorName + "_ingestor_not_exist");
    }

    private PositionStrategyResult failed(PositionStrategyContext strategyContext, ConditionConfig conditionConfig, String fromPage) {
        return createFailedResult(strategyContext, String.format("businessLines=%s, performanceNoteBusinessTypes=%s, performanceNoteExecutionStatuses=%s, fromPage=%s,",
                conditionConfig.getValue1(), conditionConfig.getValue2(), conditionConfig.getValue3(), fromPage));
    }

    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{BUSINESS_LINES, PERFORMANCE_NOTE_BUSINESS_TYPES, PERFORMANCE_NOTE_EXECUTION_STATUSES};
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        List<CrowdCondition> crowdConditions = new ArrayList<>();
        // 授信单所属业务线
        CrowdCondition conditionOne = new CrowdCondition();
        conditionOne.setValue(crowdCondition.getConditionConfig().getValue1());
        conditionOne.setCode(CREDIT_GRANT);
        conditionOne.setName("授信单所属业务线");
        conditionOne.setConfigKey(BUSINESS_LINES);
        crowdConditions.add(conditionOne);
        // 履约单商品所属业务线
        CrowdCondition conditionTwo = new CrowdCondition();
        conditionTwo.setValue(crowdCondition.getConditionConfig().getValue2());
        conditionTwo.setCode(CREDIT_GRANT);
        conditionTwo.setName("履约单商品所属业务线");
        conditionTwo.setConfigKey(PERFORMANCE_NOTE_BUSINESS_TYPES);
        crowdConditions.add(conditionTwo);

        // 履约单状态
        CrowdCondition conditionThree = new CrowdCondition();
        conditionThree.setValue(crowdCondition.getConditionConfig().getValue3());
        conditionThree.setCode(CREDIT_GRANT);
        conditionThree.setName("履约单状态");
        conditionThree.setConfigKey(PERFORMANCE_NOTE_EXECUTION_STATUSES);
        crowdConditions.add(conditionThree);

        return crowdConditions;
    }


}
