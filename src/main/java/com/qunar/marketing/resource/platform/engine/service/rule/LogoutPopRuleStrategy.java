package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.MATERIAL_FREQ_LIMIT_KEY;
import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.MATERIAL_THRESHOLD_KEY;

/**
 * @Author zichengc.li
 * @Date 2025/3/5 17:29
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.LOGOUT_POP_RULE)
@StrategyInfo(name = "未登录弹窗规则", code = RuleConstant.LOGOUT_POP_RULE, desc = "未登录弹窗规则")
public class LogoutPopRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private RedisManager redisManager;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws Exception {
        String userName = ruleContext.getReqContext().getUserName();
        String deviceId = ruleContext.getReqContext().getDiversionIdentification();

        // 用户已登录，策略校验失败
        if (StringUtils.isNotBlank(userName)) {
            return failResult(FailReasonEnum.USER_LOGIN, userName);
        }

        // 从缓存 查询频控记录
        String count = redisManager.get(String.format(MATERIAL_FREQ_LIMIT_KEY, deviceId, ruleContext.getStrategyId()));
        String threshold = redisManager.get(String.format(MATERIAL_THRESHOLD_KEY, deviceId, ruleContext.getStrategyId()));

        // 超过频控次数，策略校验失败
        if (StringUtils.isNotBlank(count) && StringUtils.isNotBlank(threshold) && Integer.parseInt(count) >= Integer.parseInt(threshold)) {
            return failResult(FailReasonEnum.FREQUENCY_FILTER, count + ">=" + threshold);
        }

        // 获取登录弹窗url
        String imageUrl = CommonUtils.getConfigParam(ruleConfig, FieldConstant.IMAGE_URL);
        List<Map<String, String>> list = Lists.newArrayList();
        list.add(ImmutableMap.of("imageUrl", imageUrl));
        ruleContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(list));
        ruleContext.getStrategyConfig().setStaticType("singleGraph");
        ruleContext.getResourceContext().setIsLoginPop(true);
        ruleContext.getResourceContext().setCardTypeEnum(CardTypeEnum.LOGIN);

        // 跳过行为策略，所以此规则谨慎使用，防止行为配置后出现不生效情况
        ruleContext.getResourceContext().setSkipAction(true);
        return successResult();
    }


}
