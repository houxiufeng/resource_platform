package com.qunar.marketing.resource.platform.engine.service.action.coupon;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.ThorCouponGrantDqInvoker;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * thor 内部业务系统发券行为
 */
@Slf4j
@Service("thorGrantCouponStrategy")
public class ThorGrantCouponStrategy implements CouponHandleStrategy {

    @Resource
    private ThorCouponGrantDqInvoker thorCouponGrantDqInvoker;


    @Override
    public ActionResult handleCoupon(ActionContext actionContext) {

        String giftId = CommonUtils.getConfigParam(actionContext, ActionConstant.GIFT_ID);
        if (StringUtils.isBlank(giftId)) {
            return ActionResult.fail(FailReasonEnum.GIFT_ID_EMPTY);
        }

        String userName = actionContext.getReqContext().getUserName();
        // 调用发券
        List<AvailableCoupon> availableCoupons = thorCouponGrantDqInvoker.couponAcquire(userName, giftId);
        if (CollectionUtils.isEmpty(availableCoupons)) {
            log.info("availableCoupons empty, userName={}, giftId={}", userName, giftId);
            QMonitor.recordOne("thorCouponGrant_result_null");
            return ActionResult.fail(FailReasonEnum.RESULT_EMPTY);
        }

        return ActionResult.success();
    }


}
