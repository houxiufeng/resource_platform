package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.CouponCenterDqInvoker;
import com.qunar.marketing.resource.platform.common.model.AppletBizCouponInfo;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 业务线优惠券最大金额
 * （小程序代金券中心）
 */
@Slf4j
@Service("BizMaxValueReplacer")
public class BizMaxValueReplacer extends AbstractReplacer {

    private final static String COPY_WRITING = "您有%s张代金券，今日下单最高省%s元";
    @Resource
    private CouponCenterDqInvoker couponCenterDqInvoker;

    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {

        String userId = null;
        try {
            // 校验用户名
            ActionContext actionContext = replaceRequest.getActionContext();
            UserRequestContext userRequestContext = actionContext.getReqContext();
            userId = userRequestContext.getUserId();
            String biz = userRequestContext.getBiz();
            if (StringUtils.isBlank(userId) || StringUtils.isBlank(biz)) {
                log.info("BizMaxValueReplacer_param_invalid, userId={}, biz={}", userId, biz);
                QMonitor.recordOne("BizMaxValueReplacer_param_invalid");
                return fieldResultMap;
            }
            // 请求代金券中心
            AppletBizCouponInfo couponInfo = couponCenterDqInvoker.getAppletCouponByBiz(biz, userId);
            if (couponInfo == null || CollectionUtils.isEmpty(couponInfo.getTab())) {
                log.info("get_applet_coupon_info_is_null, userId:{}", userId);
                QMonitor.recordOne("get_applet_coupon_info_is_null");
                return fieldResultMap;
            }

            // 取券数量和金额
            AppletBizCouponInfo.Tab tab = couponInfo.getTab().get(0);
            fieldResultMap.put(FieldConstant.COPY_WRITING, String.format(COPY_WRITING, tab.getCount(), tab.getMaxDiscountAmount()));
        } catch (Exception e) {
            log.error("BizMaxValueReplacer_error, userId={}", userId, e);
            QMonitor.recordOne("BizMaxValueReplacer_error");
        }
        return fieldResultMap;
    }

}
