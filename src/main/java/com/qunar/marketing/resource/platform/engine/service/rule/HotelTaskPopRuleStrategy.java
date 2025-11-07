package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.api.invoker.CreditGrantDqInvoker;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.Resource;
import java.util.List;

import static com.qunar.marketing.resource.platform.common.util.CommonUtils.getConfigParam;
import static com.qunar.marketing.resource.platform.common.util.CommonUtils.splitStr;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 14:27
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.HOTEL_TASK_POP_RULE)
@StrategyInfo(name = "酒店任务弹窗", code = RuleConstant.HOTEL_TASK_POP_RULE, desc = "酒店任务弹窗")
public class HotelTaskPopRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private CreditGrantDqInvoker creditGrantDqInvoker;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws Exception {
        String userName = ruleContext.getReqContext().getUserName();
        String businessLinesStr = getConfigParam(ruleConfig, ActionConstant.BUSINESS_LINES);
        String performanceNoteBusinessTypesStr = getConfigParam(ruleConfig, ActionConstant.PERFORMANCE_NOTE_BUSINESS_TYPES);
        String performanceNoteExecutionStatusesStr = getConfigParam(ruleConfig, ActionConstant.PERFORMANCE_NOTE_EXECUTION_STATUSES);
        String extractor = CommonUtils.getConfigParam(ruleConfig, RuleConstant.EXTRACTOR);
        if (StringUtils.isAnyBlank(businessLinesStr, performanceNoteBusinessTypesStr, performanceNoteExecutionStatusesStr, extractor)) {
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

        return successResultWithExtractor(ruleContext, extractor, creditNoteResponse);
    }


}
