package com.qunar.marketing.resource.platform.engine.service.action;

import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.engine.service.action.coupon.CouponHandleStrategy;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 20:22
 * @Description 券行为处理
 */
@Slf4j
@Service("couponAction")
public class CouponActionStrategy extends AbstractActionStrategy {

    @Resource
    private Map<String, CouponHandleStrategy> couponHandleStrategyMap;


    @Override
    public ActionResult doExecute(ActionContext ruleContext) throws Exception {
        // 获取策略名
        String strategyName = CommonUtils.getConfigParam(ruleContext, ActionConstant.STRATEGY);
        if (StringUtils.isBlank(strategyName) || !couponHandleStrategyMap.containsKey(strategyName)) {
            return failResult(FailReasonEnum.COUPON_HANDLER_MISSING);
        }

        // 执行策略，查询券结果
        CouponHandleStrategy couponHandleStrategy = couponHandleStrategyMap.get(strategyName);
        return buildResult(couponHandleStrategy.handleCoupon(ruleContext));
    }


}
