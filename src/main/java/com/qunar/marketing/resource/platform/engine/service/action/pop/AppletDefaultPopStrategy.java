package com.qunar.marketing.resource.platform.engine.service.action.pop;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CouponGrantQueryDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.CouponChannelEnum;
import com.qunar.marketing.resource.platform.common.enums.CouponTerminalEnum;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

import static com.qunar.marketing.resource.platform.engine.constants.ActionConstant.COUPON_DATA;

/**
 * @Author zichengc.li
 * @Date 2025/2/27 15:06
 * @Description 小程序默发券-弹窗策略
 */
@Slf4j
@Service("appletDefaultPopStrategy")
public class AppletDefaultPopStrategy implements PopHandleStrategy<CouponData> {

    @Resource
    private CouponGrantQueryDqInvoker couponGrantQueryDqInvoker;


    @Override
    public CouponData fetchPopBasic(ActionContext actionContext) {
        List<String> identityList = actionContext.getResourceContext().getIdentityEnumList();
        if (StringUtils.isEmpty(actionContext.getReqContext().getUserName()) || CollectionUtils.isEmpty(identityList)) {
            log.info("AppletDefaultCouponStrategy_userName_or_identity_empty, userName={}, strategyId={}", actionContext.getReqContext().getUserName(), actionContext.getStrategyConfig().getId());
            QMonitor.recordOne("AppletDefaultCouponStrategy_userName_or_identity_empty");
            return null;
        }
        return couponGrantQueryDqInvoker.grantQueryCoupon(actionContext.getReqContext().getUserName(), identityList.get(0), CouponTerminalEnum.WECHAT, CouponChannelEnum.COUPON);
    }


    @Override
    public String buildPopResult(ActionContext actionContext, CouponData result) {
        // 反序列化素材配置
        List<JSONObject> materialList = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        if (CollectionUtils.isEmpty(materialList)) {
            QMonitor.recordOne("appletDefaultPopStrategy_material_config_empty");
            return null;
        }

        // 封装券结果
        materialList.get(0).put(COUPON_DATA, result);
        actionContext.getResourceContext().setCardTypeEnum(CardTypeEnum.GIFT);
        return JsonUtils.toJson(materialList);
    }


}
