package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.MD5Utils;
import com.qunar.marketing.resource.platform.api.invoker.CouponAmountDqInvoker;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.invoker.AigcInvoker;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.model.dto.CouponAmountResponse;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2025/1/6 15:12
 * @Description 意图业务线最大券金额图片 替换
 */
@Slf4j
@Service("IntentBizMaxCouponImgReplacer")
public class IntentBizMaxCouponImgReplacer extends AbstractReplacer {

    public static final String REPLACE_MARK = "$$#####$$";

    public static final String AIGC_COUPON = "aigc_coupon_";

    @QMapConfig(value = "position.properties", key = "aigc_strategy_image_url_template", defaultValue = "https://qimgs.qunarzz.com/mkt_dmp_0001/$$#####$$.png")
    private String imageUrlTemplate;

    @QMapConfig(value = "position.properties", key = "aigc_strategy_max_amount", defaultValue = "200")
    private int maxAmount;

    @Resource
    private AigcInvoker aigcInvoker;

    @Resource
    private CouponAmountDqInvoker couponAmountDqInvoker;

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        String activityCode = replaceRequest.getActionContext().getStrategyConfig().getActivityCode();
        try {
            // 获取用户意图业务线
            UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(replaceRequest.getActionContext().getReqContext(), null);
            if (Objects.isNull(userIntention) || StringUtils.isEmpty(userIntention.getIntentionBiz())) {
                log.info("aigc_replace_strategy_get_user_intention_empty");
                QMonitor.recordOne("aigc_replace_strategy_get_user_intention_empty", ImmutableMap.of("activityCode", activityCode));
                return fieldResultMap;
            }
            String intentBiz = userIntention.getIntentionBiz();

            // 调用公共查券接口
            CouponAmountResponse.CouponMaxAmount couponMaxAmount = couponAmountDqInvoker.getMaxCouponAmount(replaceRequest.getActionContext().getReqContext().getUserId(), intentBiz);
            if (Objects.isNull(couponMaxAmount) || StringUtils.isEmpty(couponMaxAmount.getBiz()) || Objects.isNull(couponMaxAmount.getValue())) {
                log.info("aigc_replace_strategy_get_coupon_max_amount_null");
                QMonitor.recordOne("aigc_replace_strategy_get_coupon_max_amount_null", ImmutableMap.of("activityCode", activityCode));
                return fieldResultMap;
            }

            // 获取aigc图片url（如遇券金额是小数则向下取整）
            String aigcImageUrl = getAigcImageUrl(couponMaxAmount.getBiz(), couponMaxAmount.getValue().setScale(0, RoundingMode.FLOOR).intValueExact());
            if (StringUtils.isEmpty(aigcImageUrl)) {
                log.info("aigc_replace_strategy_get_aigc_image_url_empty");
                QMonitor.recordOne("aigc_replace_strategy_get_aigc_image_url_empty", ImmutableMap.of("activityCode", activityCode));
                return fieldResultMap;
            }

            // 用户意图业务线往下游传递
            replaceRequest.getActionContext().getResourceContext().setIntentionBiz(intentBiz);

            // 替换图片url
            log.info("aigc_replace_strategy_replace_success");
            QMonitor.recordOne("aigc_replace_strategy_replace_success", ImmutableMap.of("activityCode", activityCode));

            fieldResultMap.put(FieldConstant.IMAGE_URL, aigcImageUrl);
        } catch (Exception e) {
            log.error("aigc_replace_strategy_replace_error", e);
            QMonitor.recordOne("aigc_replace_strategy_replace_error", ImmutableMap.of("activityCode", activityCode));
        }
        return fieldResultMap;
    }


    /**
     * 获取待替换的aigc图片url
     *
     * @param biz    业务线，如FLIGHT
     * @param amount 券金额（元），如30
     * @return
     */
    private String getAigcImageUrl(String biz, int amount) {
        // 金额过滤
        if (amount > maxAmount || amount <= 0) {
            QMonitor.recordOne("aigc_strategy_max_amount_is_exceeded", ImmutableMap.of("biz", biz));
            return null;
        }
        // 将业务线+券金额进行拼接
        String splitStr = biz + "-" + amount;
        // 正则替换，得到完整图片url
        String imageUrl = imageUrlTemplate.replace(REPLACE_MARK, MD5Utils.md5(splitStr));
        // 缓存查询到了就直接返回图片url
        String key = AIGC_COUPON + splitStr;
        // 获取缓存的图片
        return aigcInvoker.getCacheImage(key, imageUrl);
    }


}
