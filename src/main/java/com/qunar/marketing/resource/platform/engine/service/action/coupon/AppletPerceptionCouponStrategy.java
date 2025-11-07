package com.qunar.marketing.resource.platform.engine.service.action.coupon;

import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.ResourcePerceptionCouponDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.IdentityEnum;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.AppletCouponBannerVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.enums.CouponQueryTypeEnum.MARKET_COUPON;

/**
 * @Author zichengc.li
 * @Date 2025/2/27 10:17
 * @Description 小程序券流程感知-市场券
 */
@Slf4j
@Service("appletPerceptionCouponStrategy")
public class AppletPerceptionCouponStrategy implements CouponHandleStrategy {

    public static final String BIZ_DESC = "bizDesc";

    @QMapConfig(value = "resource.properties", key = "perception_coupon_back_up_biz_desc", defaultValue = "优惠券")
    private static String backUpBizDesc;

    @Resource
    private ResourcePerceptionCouponDqInvoker resourcePerceptionCouponDqInvoker;


    @Override
    public ActionResult handleCoupon(ActionContext actionContext) {
        // 反序列化素材配置
        List<AppletCouponBannerVo> appletCoupons = Lists.newArrayList();
        if (StringUtils.isNotBlank(actionContext.getStrategyConfig().getContentConfig())) {
            List<AppletCouponBannerVo> staticAppletCoupons = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, AppletCouponBannerVo.class));
            if (CollectionUtils.isNotEmpty(staticAppletCoupons)) {
                appletCoupons.addAll(staticAppletCoupons.stream().filter(x -> !x.allEmptyRecord()).collect(Collectors.toList()));
            }
        }

        // 资源位流程感知查发券
        UserRequestContext reqContext = actionContext.getReqContext();
        CouponData couponData = resourcePerceptionCouponDqInvoker.queryGrantPerceptionCoupon(reqContext.getUserName(), reqContext.getActivityId(), reqContext.getBiz(), reqContext.getCParam(), MARKET_COUPON.getCode());
        if (Objects.isNull(couponData) || CollectionUtils.isEmpty(couponData.getSuccess())) {
            QMonitor.recordOne("get_perception_available_coupon_is_null");
            return ActionResult.fail(FailReasonEnum.RESULT_EMPTY);
        }

        // 券结果转换为前端需要的格式
        List<AppletCouponBannerVo> dynamicAppletCoupons = couponData.getSuccess().stream().map(availableCoupon -> transformData(availableCoupon, couponData.getEndDate())).collect(Collectors.toList());

        // 结果封装
        appletCoupons.addAll(0, dynamicAppletCoupons);
        AppletCouponBannerVo.fillBgImg(appletCoupons, actionContext.getStrategyConfig().getContentConfig());
        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(appletCoupons));
        IdentityEnum identityEnum = Optional.ofNullable(actionContext.getResourceContext().getIdentityEnumList()).map(x -> x.get(0)).map(IdentityEnum::valueOf).orElse(null);
        actionContext.getResourceContext().setCouponType(Optional.ofNullable(identityEnum).map(IdentityEnum::getCode).orElse(null));
        return ActionResult.success();
    }


    public static AppletCouponBannerVo transformData(AvailableCoupon availableCoupon, Long endDate) {
        AppletCouponBannerVo appletCouponBannerVo = new AppletCouponBannerVo();
        appletCouponBannerVo.setTitle(availableCoupon.getCouponValue().getNumber());
        appletCouponBannerVo.setType(String.valueOf(availableCoupon.getCouponValue().getType()));
        appletCouponBannerVo.setDesc(availableCoupon.getCouponCondition());
        appletCouponBannerVo.setName(availableCoupon.getCouponName());
        appletCouponBannerVo.setEndDate(endDate);
        Map<String, String> extendParam = availableCoupon.getExtendParam();
        String bizDesc = MapUtils.isNotEmpty(extendParam) ? extendParam.get(BIZ_DESC) : backUpBizDesc;
        appletCouponBannerVo.setBizDesc(bizDesc);
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setAppUrl(x.getAppUrl()));
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setQqMiniUrl(x.getQqMiniUrl()));
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setWxMiniUrl(x.getWxMiniUrl()));
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setTouchUrl(x.getTouchUrl()));
        return appletCouponBannerVo;
    }


}
