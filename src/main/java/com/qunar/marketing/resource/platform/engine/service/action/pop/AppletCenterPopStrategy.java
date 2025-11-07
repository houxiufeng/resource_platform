package com.qunar.marketing.resource.platform.engine.service.action.pop;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CouponCenterDqInvoker;
import com.qunar.marketing.resource.platform.common.model.AppletBizCouponInfo;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.engine.constants.ActionConstant.COUPON_DATA;

/**
 * @Author zichengc.li
 * @Date 2025/2/27 14:58
 * @Description 小程序代金券中心-弹窗策略
 */
@Slf4j
@Service("appletCenterPopStrategy")
public class AppletCenterPopStrategy implements PopHandleStrategy<AppletBizCouponInfo> {

    @Resource
    private CouponCenterDqInvoker couponCenterDqInvoker;


    @Override
    public AppletBizCouponInfo fetchPopBasic(ActionContext actionContext) {
        return couponCenterDqInvoker.getAppletCouponByBiz(actionContext.getReqContext().getBiz(), actionContext.getReqContext().getUserId());
    }


    @Override
    public String buildPopResult(ActionContext actionContext, AppletBizCouponInfo result) {
        // 对象转换
        CouponData couponData = new CouponData();
        List<AvailableCoupon> collect = result.getCouponList().stream().map(item -> {
            AvailableCoupon availableCoupon = new AvailableCoupon();
            availableCoupon.setCouponName(item.getCouponName());
            availableCoupon.setCouponValue(item.getCouponValue());
            availableCoupon.setCouponCondition(item.getDesc());
            return availableCoupon;
        }).collect(Collectors.toList());
        couponData.setSuccess(collect);

        // 反序列化素材配置
        List<JSONObject> materialList = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        if (CollectionUtils.isEmpty(materialList)) {
            QMonitor.recordOne("appletCenterPopStrategy_material_config_empty");
            return null;
        }

        // 封装券结果
        materialList.get(0).put(COUPON_DATA, couponData);
        actionContext.getResourceContext().setCardTypeEnum(CardTypeEnum.GIFT);
        return JsonUtils.toJson(materialList);
    }


}
