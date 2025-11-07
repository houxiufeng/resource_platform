package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.List;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.NUM_ONE;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.NUM_ZERO;

@Task(value = RuleConstant.KEYWORD_MATCH_RULE)
@Slf4j
@StrategyInfo(name = "前端搜索匹配", code = RuleConstant.KEYWORD_MATCH_RULE, desc = "前端搜索匹配")
public class KeywordMatchStrategy extends AbstractRuleStrategy {

    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) {
        // 获取上下文参数
        UserRequestContext userRequestContext = ruleContext.getReqContext();
        ruleContext.getResourceContext().setStrategy(this.getClass().getSimpleName());

        String keyword = userRequestContext.getKeyword();
        //用户输入为空 ，默认匹配全部
        if (StringUtils.isBlank(keyword)) {
            return successResult();
        }

        String keywordConfig = CommonUtils.getConfigParam(ruleConfig, RuleConstant.KEYWORD);
        String keywordMatchType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.KEYWORD_MATCH_TYPE);

        //关键词配置为空
        if (StringUtils.isBlank(keywordConfig)) {
            return failResult(FailReasonEnum.CONFIG_GET_NULL);
        }

        //策略配置错误 0：模糊匹配 1：精准匹配
        if (!String.valueOf(NUM_ONE).equals(keywordMatchType) && !String.valueOf(NUM_ZERO).equals(keywordMatchType)) {
            return failResult(FailReasonEnum.CONFIG_SET_ERROR);
        }

        //模糊匹配
        if (String.valueOf(NUM_ZERO).equals(keywordMatchType)) {
            if (keywordConfig.contains(keyword)) {
                return successResult();
            }
            return failResult(FailReasonEnum.KEYWORD_MISSED);
        }

        List<String> keywords = CommonConstant.COMMA_SPLITTER.splitToList(keywordConfig);
        if (CollectionUtils.isEmpty(keywords)) {
            return failResult(FailReasonEnum.CONFIG_GET_NULL);
        }

        //精准匹配
        if (keywords.contains(keyword)) {
            return successResult();
        }
        return failResult(FailReasonEnum.KEYWORD_MISSED);
    }
}
