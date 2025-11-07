package com.qunar.marketing.resource.platform.engine.service.action;

import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.engine.service.action.pop.PopHandleStrategy;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2025/2/26 20:53
 * @Description 弹窗行为策略
 */
@Slf4j
@Service("popAction")
public class PopActionStrategy<R> extends AbstractActionStrategy {

    @Resource
    private Map<String, PopHandleStrategy<R>> popHandleStrategyMap;


    @Override
    public ActionResult doExecute(ActionContext actionContext) throws Exception {
        // 获取策略名
        String strategyName = CommonUtils.getConfigParam(actionContext, ActionConstant.STRATEGY);
        if (StringUtils.isBlank(strategyName) || !popHandleStrategyMap.containsKey(strategyName)) {
            return failResult(FailReasonEnum.COUPON_HANDLER_MISSING);
        }

        // 执行策略，获取弹窗基础数据（三方接口...）
        PopHandleStrategy<R> popStrategy = popHandleStrategyMap.get(strategyName);
        R result = popStrategy.fetchPopBasic(actionContext);
        if (Objects.isNull(result)) {
            return failResult(FailReasonEnum.RESULT_EMPTY);
        }

        // 构造弹窗返回结果
        String materialJson = popStrategy.buildPopResult(actionContext, result);
        if (StringUtils.isEmpty(materialJson)) {
            return failResult(FailReasonEnum.RESULT_EMPTY);
        }

        // 封装弹窗返回结果
        actionContext.getStrategyConfig().setContentConfig(materialJson);
        return ActionResult.success();
    }


}
