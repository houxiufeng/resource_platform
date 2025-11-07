package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Maps;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.UserHistoryActionTypeEnum;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * 用户行为策略
 */
@Slf4j
@Task(value = RuleConstant.USER_HISTORY_RULE)
@StrategyInfo(name = "用户行为对应业务素材", code = RuleConstant.USER_HISTORY_RULE, desc = "用户行为对应业务素材")
public class UserHistoryRuleStrategy extends AbstractRuleStrategy {


    private static final String ALL_BUSINESS_TYPE = "ALL";

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @SneakyThrows
    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) {
        // 获取策略配置
        String businessType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.BUSINESS_TYPE);
        String days = CommonUtils.getConfigParam(ruleConfig, RuleConstant.DAYS);
        String actionType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.ACTION_TYPE);

        // 获取用户信息
        UserRequestContext userRequestContext = ruleContext.getReqContext();

        ruleContext.getResourceContext().setStrategy(this.getClass().getSimpleName());

        //兜底逻辑，配置的全部业务线，优先级要最低
        if (businessType.contains(ALL_BUSINESS_TYPE)) {
            ruleContext.getResourceContext().setIntentionBiz(ALL_BUSINESS_TYPE);
            ruleContext.getResourceContext().setBelongBiz(StringUtils.defaultString(businessType));
            return successResult();
        }

        String userLatestBusinessType = queryLastBusinessType(userRequestContext, Long.parseLong(days), SPLITTER_COMMA.splitToList(actionType));
        List<String> businessTypeList = SPLITTER_COMMA.splitToList(businessType);
        log.info("用户最近业务类型={},配置业务类型={},天数={},行为类型={}", userLatestBusinessType, businessType, days, actionType);
        if (businessTypeList.contains(userLatestBusinessType)) {
            ruleContext.getResourceContext().setIntentionBiz(StringUtils.defaultString(userLatestBusinessType));
            ruleContext.getResourceContext().setBelongBiz(StringUtils.defaultString(businessType));
            return successResult();
        }
        return failResult(FailReasonEnum.USER_HISTORY_NOT_PASS);
    }

    /**
     * 获取用户最后一次的业务类型
     *
     * @param userRequestContext 参数
     * @param days               行为天数
     * @param userActionTypeList 参数
     * @return 业务类型
     */
    private String queryLastBusinessType(UserRequestContext userRequestContext, long days, List<String> userActionTypeList) {

        Map<String, Long> userHistoryActionTypeMap = Maps.newHashMap();
        userActionTypeList.forEach(actionType -> {
            UserHistoryActionTypeEnum userHistoryActionTypeEnum = UserHistoryActionTypeEnum.getEnumByName(actionType);
            if (userHistoryActionTypeEnum == null) {
                return;
            }
            userHistoryActionTypeMap.put(userHistoryActionTypeEnum.name(), days);
        });

        UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(userRequestContext, userHistoryActionTypeMap);
        if (userIntention == null || StringUtils.isBlank(userIntention.getIntentionBiz())) {
            return null;
        }
        return userIntention.getIntentionBiz();
    }

}
