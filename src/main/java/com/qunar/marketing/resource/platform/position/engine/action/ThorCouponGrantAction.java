package com.qunar.marketing.resource.platform.position.engine.action;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.ThorCouponGrantDqInvoker;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractAction;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * thor 内部业务系统发券行为
 */
@Slf4j
@Task(value = "thorCouponGrant")
@StrategyInfo(name = "thor发券", code = "thorCouponGrant", desc = "thor内部业务系统发券")
public class ThorCouponGrantAction extends AbstractAction {

    @Resource
    private ThorCouponGrantDqInvoker thorCouponGrantDqInvoker;

    private static final String CODE = "thorCouponGrant";

    private static final String GIFT_ID = "giftId";


    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取上下文信息
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        // 获取配置信息
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String giftId = conditionConfig.getValue1();
        if (StringUtils.isBlank(giftId)) {
            return createActionResult(strategyContext, "thorCouponGrant gift id blank");
        }
        // 获取用户信息
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        String userName = userRequestContext.getUserName();
        // 调用发券
        List<AvailableCoupon> availableCoupons = thorCouponGrantDqInvoker.couponAcquire(userName, giftId);
        if (CollectionUtils.isEmpty(availableCoupons)) {
            log.info("调用发券结果为空, userName:{}, giftId:{}", userName, giftId);
            QMonitor.recordOne("thorCouponGrant_result_null");
        }

        return createActionResult(strategyContext, String.format("ThorCouponGrantStrategy_result=%s", JsonUtils.toJson(availableCoupons)));
    }

    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{GIFT_ID};
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        CrowdCondition tagCodeCondition = new CrowdCondition();
        tagCodeCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        tagCodeCondition.setCode(CODE);
        tagCodeCondition.setName("礼包Id");
        tagCodeCondition.setConfigKey(GIFT_ID);
        return Lists.newArrayList(tagCodeCondition);
    }
}
