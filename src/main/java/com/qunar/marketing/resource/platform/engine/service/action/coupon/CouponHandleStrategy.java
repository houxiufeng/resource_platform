package com.qunar.marketing.resource.platform.engine.service.action.coupon;

import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 20:25
 * @Description
 */
public interface CouponHandleStrategy {


    /**
     * 券处理
     *
     * @param actionContext 行为请求上下文
     * @return 行为结果
     */
    ActionResult handleCoupon(ActionContext actionContext);


}
