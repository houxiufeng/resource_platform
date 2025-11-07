package com.qunar.marketing.resource.platform.engine.service.action.coupon;

import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CouponGrantQueryDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.CouponChannelEnum;
import com.qunar.marketing.resource.platform.common.enums.CouponTerminalEnum;
import com.qunar.marketing.resource.platform.common.enums.IdentityEnum;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.model.vo.AppletCouponBannerVo;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * @Author zichengc.li
 * @Date 2025/2/27 9:53
 * @Description 小程序默发-券策略
 */
@Slf4j
@Service("appletDefaultCouponStrategy")
public class AppletDefaultCouponStrategy implements CouponHandleStrategy {

    private static final String TAG_TITLE = "最高减";

    private static final String MATERIAL_TYPE = "coupon";

    @QMapConfig(value = "position.properties", key = "applet_coupon_icon_url", defaultValue = "https://qimgs.qunarzz.com/wpf_newmpic_001/e729215282f3479b311756df9bd01a24.png")
    private String appletCouponIconUrl;

    @Resource
    private ResourcePositionService resourcePositionService;

    @Resource
    private CouponGrantQueryDqInvoker couponGrantQueryDqInvoker;


    @Override
    public ActionResult handleCoupon(ActionContext actionContext) {
        if (StringUtils.isBlank(actionContext.getReqContext().getUserName()) || CollectionUtils.isEmpty(actionContext.getResourceContext().getIdentityEnumList())) {
            return ActionResult.fail(FailReasonEnum.PARAM_ILLEGAL);
        }

        List<AppletCouponBannerVo> appletCouponBannerVoList = Lists.newArrayList();
        if (StringUtils.isNotBlank(actionContext.getStrategyConfig().getContentConfig())) {
            JavaType javaType = JsonUtils.buildCollectionType(List.class, AppletCouponBannerVo.class);
            List<AppletCouponBannerVo> appletCouponBannerVos = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), javaType);
            if (CollectionUtils.isNotEmpty(appletCouponBannerVos)) {
                appletCouponBannerVoList.addAll(appletCouponBannerVos.stream().filter(x -> !x.allEmptyRecord()).collect(Collectors.toList()));
            }
        }

        if (!resourcePositionService.filterActivityId(actionContext.getReqContext().getActivityId())) {
            return ActionResult.fail(FailReasonEnum.ACTIVITY_FILTER);
        }

        CouponData couponData = couponGrantQueryDqInvoker.grantQueryCoupon(actionContext.getReqContext().getUserName(), actionContext.getResourceContext().getIdentityEnumList().get(0),
                CouponTerminalEnum.WECHAT, CouponChannelEnum.COUPON);
        if (couponData == null || CollectionUtils.isEmpty(couponData.getSuccess())) {
            QMonitor.recordOne("get_available_coupon_is_null");
            return ActionResult.fail(FailReasonEnum.RESULT_EMPTY);
        }

        // 请求的券信息被转化成前端需要的格式
        List<AppletCouponBannerVo> transformedCouponData = couponData.getSuccess().stream().map(this::transformData).collect(Collectors.toList());
        appletCouponBannerVoList.addAll(0, transformedCouponData);
        AppletCouponBannerVo.fillBgImg(appletCouponBannerVoList, actionContext.getStrategyConfig().getContentConfig());
        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(appletCouponBannerVoList));
        IdentityEnum identityEnum = Optional.ofNullable(actionContext.getResourceContext().getIdentityEnumList()).map(x -> x.get(0)).map(IdentityEnum::valueOf).orElse(null);
        actionContext.getResourceContext().setCouponType(Optional.ofNullable(identityEnum).map(IdentityEnum::getCode).orElse(null));
        return ActionResult.success();
    }


    private AppletCouponBannerVo transformData(AvailableCoupon availableCoupon) {
        AppletCouponBannerVo appletCouponBannerVo = new AppletCouponBannerVo();
        appletCouponBannerVo.setTagTitle(TAG_TITLE);
        appletCouponBannerVo.setTitle(availableCoupon.getCouponValue().getNumber());
        appletCouponBannerVo.setType(String.valueOf(availableCoupon.getCouponValue().getType()));
        appletCouponBannerVo.setDesc(availableCoupon.getCouponCondition());
        appletCouponBannerVo.setName(availableCoupon.getCouponName());
        appletCouponBannerVo.setIconImage(appletCouponIconUrl);
        appletCouponBannerVo.setMaterialType(MATERIAL_TYPE);
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setAppUrl(x.getAppUrl()));
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setQqMiniUrl(x.getQqMiniUrl()));
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setWxMiniUrl(x.getWxMiniUrl()));
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setTouchUrl(x.getTouchUrl()));
        return appletCouponBannerVo;
    }


}
