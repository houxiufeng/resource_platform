package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CouponGrantQueryDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.CouponChannelEnum;
import com.qunar.marketing.resource.platform.common.enums.CouponTerminalEnum;
import com.qunar.marketing.resource.platform.common.enums.IdentityEnum;
import com.qunar.marketing.resource.platform.common.invoker.CouponInvoker;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.vo.AppletCouponBannerVo;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AppletCouponService implements ExternalDependencyService {
    private static final String MATERIAL_TYPE = "coupon";
    private static final String TAG_TITLE = "最高减";
    /**
     * 小程序banner券 icon url
     */
    @QMapConfig(value = "position.properties", key = "applet_coupon_icon_url", defaultValue = "https://qimgs.qunarzz.com/wpf_newmpic_001/e729215282f3479b311756df9bd01a24.png")
    private String appletCouponIconUrl;

    @QMapConfig(value = "position.properties", key = "filter_activity_is_set", defaultValue = "homePageyaoKa")
    private Set<String> filterActivityIdSet;

    @Resource
    private ResourcePositionService resourcePositionService;


    @Resource
    private CouponGrantQueryDqInvoker couponGrantQueryDqInvoker;
    @Resource
    private CouponInvoker couponInvoker;

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        if (StringUtils.isBlank(strategyContext.getUserRequestContext().getUserName()) || CollectionUtils.isEmpty(strategyContext.getResultInfo().getIdentityEnums())) {
            return false;
        }
        PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain();
        String contentConfig = promoteActivityStrategyHistoryDomain.getContentConfig();
        List<AppletCouponBannerVo> appletCouponBannerVoList = Lists.newArrayList();
        if (StringUtils.isNotBlank(contentConfig)) {
            JavaType javaType = JsonUtils.buildCollectionType(List.class, AppletCouponBannerVo.class);
            List<AppletCouponBannerVo> appletCouponBannerVos = JsonUtils.fromJson(contentConfig, javaType);
            if (CollectionUtils.isNotEmpty(appletCouponBannerVos)) {
                appletCouponBannerVoList.addAll(appletCouponBannerVos.stream().filter(x -> !x.allEmptyRecord()).collect(Collectors.toList()));
            }
        }
        if (!resourcePositionService.filterActivityId(strategyContext.getUserRequestContext().getActivityId())) {
            return false;
        }

        CouponData couponData = couponGrantQueryDqInvoker.grantQueryCoupon(strategyContext.getUserRequestContext().getUserName(), strategyContext.getResultInfo().getIdentityEnums().get(0),
                CouponTerminalEnum.WECHAT, CouponChannelEnum.COUPON);
        if (couponData == null || CollectionUtils.isEmpty(couponData.getSuccess())) {
            log.error("get_available_coupon_is_null");
            QMonitor.recordOne("get_available_coupon_is_null");
            return false;
        }
        //请求的券信息被转化成前端需要的格式
        List<AppletCouponBannerVo> transformedCouponData = couponData.getSuccess().stream().map(this::transformData).collect(Collectors.toList());
        appletCouponBannerVoList.addAll(0, transformedCouponData);
        AppletCouponBannerVo.fillBgImg(appletCouponBannerVoList, contentConfig);
        strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain().setContentConfig(JsonUtils.toJson(appletCouponBannerVoList));
        IdentityEnum identityEnum = Optional.ofNullable(strategyContext.getResultInfo().getIdentityEnums()).map(x -> x.get(0)).map(IdentityEnum::valueOf).orElse(null);
        strategyContext.getResultInfo().setCouponType(Optional.ofNullable(identityEnum).map(IdentityEnum::getCode).orElse(null));
        return true;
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
