package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.ResourcePerceptionCouponDqInvoker;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

import static com.qunar.marketing.resource.platform.common.enums.CouponQueryTypeEnum.MARKET_COUPON;

/**
 * 用户查发券
 */
@Slf4j
@Service
public class QueryGrantCouponService implements ExternalDependencyService {

    @Resource
    private ResourcePerceptionCouponDqInvoker resourcePerceptionCouponDqInvoker;


    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        // 资源位流程感知查发券
        UserRequestContext reqContext = strategyContext.getUserRequestContext();
        CouponData couponData = resourcePerceptionCouponDqInvoker.queryGrantPerceptionCoupon(reqContext.getUserName(), reqContext.getActivityId(), reqContext.getBiz(), reqContext.getCParam(), MARKET_COUPON.getCode());
        if (Objects.isNull(couponData) || CollectionUtils.isEmpty(couponData.getSuccess())) {
            log.info("QueryGrantCouponService_coupon_null, userName={}, activityId={}, biz={}", reqContext.getUserName(), reqContext.getActivityId(), reqContext.getBiz());
            QMonitor.recordOne("QueryGrantCouponService_coupon_null");
            return false;
        }
        strategyContext.getResultInfo().setCouponData(couponData);
        return true;
    }

}
