package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.ResourcePerceptionCouponDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.IdentityEnum;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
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
 * @Date 2024/11/11 19:07
 * @Description
 */
@Slf4j
@Service
public class PerceptionCouponService implements ExternalDependencyService {

    public static final String BIZ_DESC = "bizDesc";

    @QMapConfig(value = "resource.properties", key = "perception_coupon_back_up_biz_desc", defaultValue = "优惠券")
    private static String backUpBizDesc;

    @Resource
    private ResourcePerceptionCouponDqInvoker resourcePerceptionCouponDqInvoker;


    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        String contentConfig = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain().getContentConfig();
        List<AppletCouponBannerVo> appletCouponBannerVoList = Lists.newArrayList();
        if (StringUtils.isNotBlank(contentConfig)) {
            JavaType javaType = JsonUtils.buildCollectionType(List.class, AppletCouponBannerVo.class);
            List<AppletCouponBannerVo> appletCouponBannerVos = JsonUtils.fromJson(contentConfig, javaType);
            if (CollectionUtils.isNotEmpty(appletCouponBannerVos)) {
                appletCouponBannerVoList.addAll(appletCouponBannerVos.stream().filter(x -> !x.allEmptyRecord()).collect(Collectors.toList()));
            }
        }
        // 资源位流程感知查发券
        UserRequestContext reqContext = strategyContext.getUserRequestContext();
        CouponData couponData = resourcePerceptionCouponDqInvoker.queryGrantPerceptionCoupon(reqContext.getUserName(), reqContext.getActivityId(), reqContext.getBiz(), reqContext.getCParam(), MARKET_COUPON.getCode());
        if (Objects.isNull(couponData) || CollectionUtils.isEmpty(couponData.getSuccess())) {
            QMonitor.recordOne("get_perception_available_coupon_is_null");
            return false;
        }
        // 请求的券信息被转化成前端需要的格式
        List<AppletCouponBannerVo> transformedCouponData = couponData.getSuccess().stream()
                .map(availableCoupon -> transformData(availableCoupon, couponData.getEndDate())).collect(Collectors.toList());
        appletCouponBannerVoList.addAll(0, transformedCouponData);
        AppletCouponBannerVo.fillBgImg(appletCouponBannerVoList, contentConfig);
        strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain().setContentConfig(JsonUtils.toJson(appletCouponBannerVoList));
        IdentityEnum identityEnum = Optional.ofNullable(strategyContext.getResultInfo().getIdentityEnums()).map(x -> x.get(0)).map(IdentityEnum::valueOf).orElse(null);
        strategyContext.getResultInfo().setCouponType(Optional.ofNullable(identityEnum).map(IdentityEnum::getCode).orElse(null));
        return true;
    }


    private AppletCouponBannerVo transformData(AvailableCoupon availableCoupon, Long endDate) {
        AppletCouponBannerVo appletCouponBannerVo = new AppletCouponBannerVo();
        appletCouponBannerVo.setTitle(availableCoupon.getCouponValue().getNumber());
        appletCouponBannerVo.setType(String.valueOf(availableCoupon.getCouponValue().getType()));
        appletCouponBannerVo.setDesc(availableCoupon.getCouponCondition());
        appletCouponBannerVo.setName(availableCoupon.getCouponName());
        appletCouponBannerVo.setEndDate(endDate);
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setAppUrl(x.getAppUrl()));
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setQqMiniUrl(x.getQqMiniUrl()));
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setWxMiniUrl(x.getWxMiniUrl()));
        Optional.ofNullable(availableCoupon.getBizProperty()).ifPresent(x -> appletCouponBannerVo.setTouchUrl(x.getTouchUrl()));
        Map<String, String> extendParam = availableCoupon.getExtendParam();
        String bizDesc = MapUtils.isNotEmpty(extendParam) ? extendParam.get(BIZ_DESC) : backUpBizDesc;
        appletCouponBannerVo.setBizDesc(bizDesc);
        return appletCouponBannerVo;
    }


}
