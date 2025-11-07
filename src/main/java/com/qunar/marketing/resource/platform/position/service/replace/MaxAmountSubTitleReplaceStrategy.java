package com.qunar.marketing.resource.platform.position.service.replace;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.CouponAmountDqV2Invoker;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceContentRequest;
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
 * @Date 2024/9/18 16:33
 * @Description 意向业务线最大券金额替换策略，需求：FD-283095
 */
@Slf4j
@Service
public class MaxAmountSubTitleReplaceStrategy extends ReplaceStrategy {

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
    public String getCopyWriting(ReplaceContentRequest request) {
        String activityCode = request.getActivityCode();
        String userName = request.getUserRequestContext().getUserName();

        // 获取意图业务线
        UserIntentionResponse.UserIntention userIntentionInfo = userIntentionDqInvoker.getUserIntention(request.getUserRequestContext(), null);
        if (Objects.isNull(userIntentionInfo) || StringUtils.isEmpty(userIntentionInfo.getIntentionBiz())) {
            log.info("max_amount_sub_title_strategy_user_intention_null, userName={}, activityCode={}", userName, activityCode);
            QMonitor.recordOne("max_amount_sub_title_strategy_user_intention_null");
            return null;
        }

        // 业务线描述映射
        String bizDesc = bizMap.get(userIntentionInfo.getIntentionBiz());
        if (StringUtils.isEmpty(bizDesc)) {
            log.info("max_amount_sub_title_strategy_biz_desc_empty, userName={}, activityCode={}, biz={}", userName, activityCode, userIntentionInfo.getIntentionBiz());
            QMonitor.recordOne("max_amount_sub_title_strategy_biz_desc_empty");
            return null;
        }

        // 获取最大券金额
        Integer couponAmount = couponAmountDqV2Invoker.getMaxCouponAmount(request.getUserRequestContext().getUserId(), userIntentionInfo.getIntentionBiz(), minAmount, maxAmount);
        if (Objects.isNull(couponAmount)) {
            log.info("max_amount_sub_title_strategy_coupon_amount_null, userName={}, activityCode={}, bizDesc={}", userName, activityCode, bizDesc);
            QMonitor.recordOne("max_amount_sub_title_strategy_coupon_amount_null");
            return null;
        }

        // 组装副标题，如：机票30元
        log.info("max_amount_sub_title_strategy_get_success, userName={}, activityCode={}, bizDesc={}, maxCouponAmount={}", userName, activityCode, bizDesc, couponAmount);
        QMonitor.recordOne("max_amount_sub_title_strategy_get_success");
        return bizDesc + couponAmount + "元";
    }


}
