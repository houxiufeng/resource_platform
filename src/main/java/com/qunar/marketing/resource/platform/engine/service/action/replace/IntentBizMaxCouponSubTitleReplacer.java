package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.CouponAmountDqV2Invoker;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2025/1/7 15:09
 * @Description 意图业务线最大券金额副标题 替换
 */
@Slf4j
@Service("IntentBizMaxCouponSubTitleReplacer")
public class IntentBizMaxCouponSubTitleReplacer extends AbstractReplacer {

    /**
     * 业务线描述映射
     */
    @QMapConfig(value = "resource.properties", key = "user_intention_biz_desc_map", defaultValue = "FLIGHT:机票;TRAIN:火车;TICKET:门票;HOTEL:酒店")
    public static Map<String, String> bizMap;

    /**
     * 券金额下限
     */
    @QMapConfig(value = "invoker.properties", key = "coupon_max_amount_real_coupon_value_lower", defaultValue = "1")
    public static Integer minAmount;

    /**
     * 券金额上限
     */
    @QMapConfig(value = "invoker.properties", key = "coupon_max_amount_real_coupon_value_upper", defaultValue = "99")
    public static Integer maxAmount;

    @Resource
    private CouponAmountDqV2Invoker couponAmountDqV2Invoker;

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        String activityCode = replaceRequest.getActionContext().getStrategyConfig().getActivityCode();
        UserRequestContext reqContext = replaceRequest.getActionContext().getReqContext();
        String userName = reqContext.getUserName();

        // 获取意图业务线
        UserIntentionResponse.UserIntention userIntentionInfo = userIntentionDqInvoker.getUserIntention(reqContext, null);
        if (Objects.isNull(userIntentionInfo) || StringUtils.isEmpty(userIntentionInfo.getIntentionBiz())) {
            log.info("max_amount_sub_title_strategy_user_intention_null, userName={}, activityCode={}", userName, activityCode);
            QMonitor.recordOne("max_amount_sub_title_strategy_user_intention_null");
            return fieldResultMap;
        }

        // 业务线描述映射
        String bizDesc = bizMap.get(userIntentionInfo.getIntentionBiz());
        if (StringUtils.isEmpty(bizDesc)) {
            log.info("max_amount_sub_title_strategy_biz_desc_empty, userName={}, activityCode={}, biz={}", userName, activityCode, userIntentionInfo.getIntentionBiz());
            QMonitor.recordOne("max_amount_sub_title_strategy_biz_desc_empty");
            return fieldResultMap;
        }

        // 获取最大券金额
        Integer couponAmount = couponAmountDqV2Invoker.getMaxCouponAmount(reqContext.getUserId(), userIntentionInfo.getIntentionBiz(), minAmount, maxAmount);
        if (Objects.isNull(couponAmount)) {
            log.info("max_amount_sub_title_strategy_coupon_amount_null, userName={}, activityCode={}, bizDesc={}", userName, activityCode, bizDesc);
            QMonitor.recordOne("max_amount_sub_title_strategy_coupon_amount_null");
            return fieldResultMap;
        }

        // 组装副标题，如：机票30元
        log.info("max_amount_sub_title_strategy_get_success, userName={}, activityCode={}, bizDesc={}, maxCouponAmount={}", userName, activityCode, bizDesc, couponAmount);
        QMonitor.recordOne("max_amount_sub_title_strategy_get_success");
        fieldResultMap.put(FieldConstant.COPY_WRITING, bizDesc + couponAmount + "元");
        return fieldResultMap;
    }


}
