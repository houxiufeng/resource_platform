package com.qunar.marketing.resource.platform.engine.service.action.coupon;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CrossCouponDqInvoker;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency.CrossNewCouponService;
import com.qunar.marketing.resource.platform.position.model.CrossCouponResponse;
import com.qunar.marketing.resource.platform.position.model.vo.AppletCouponBannerVo;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 20:27
 * @Description 交叉新客-券策略
 */
@Slf4j
@Service("crossNewCouponStrategy")
public class CrossNewCouponStrategy implements CouponHandleStrategy {

    private static String COUPON_TYPE_CROSS = "cross";

    private static String MINI_PROGRAM_ORDER_LIST = "mini_program_order_list";

    private static final Map<String, String> COUPON_TYPE_MAP = ImmutableMap.of("RMB", "0", "DISCOUNT", "1");

    @QMapConfig(value = "resource.properties", key = "jiaochaquanTestSwitch", defaultValue = "false")
    private static boolean jiaochaquanTestSwitch;

    @QMapConfig(value = "resource.properties", key = "jiaochaquanTestText", defaultValue = "")
    private static String jiaochaquanTestText;

    @Resource
    private CrossCouponDqInvoker crossCouponDqInvoker;

    @Resource
    private ResourcePositionService resourcePositionService;


    @Override
    public ActionResult handleCoupon(ActionContext actionContext) {

        if (StringUtils.isBlank(actionContext.getReqContext().getUserId()) || StringUtils.isBlank(actionContext.getReqContext().getUserName())) {
            return ActionResult.fail(FailReasonEnum.PARAM_ILLEGAL);
        }

        if (!resourcePositionService.filterActivityId(actionContext.getReqContext().getActivityId())) {
            return ActionResult.fail(FailReasonEnum.ACTIVITY_FILTER);
        }

        CrossCouponResponse.CrossCouponDto crossCoupon = crossCouponDqInvoker.crossCoupon(actionContext.getReqContext().getUserId(), actionContext.getReqContext().getUserName(), MINI_PROGRAM_ORDER_LIST);
        log.info("查询交叉券新入参：userId={},userName={}，出参：{}", actionContext.getReqContext().getUserId(), actionContext.getReqContext().getUserName(), JsonUtils.toJson(crossCoupon));
        if (jiaochaquanTestSwitch) {
            crossCoupon = new CrossCouponResponse.CrossCouponDto();
            crossCoupon.setShowData(JsonUtils.fromJson(jiaochaquanTestText, CrossNewCouponService.ShowData.class));
        }

        if (crossCoupon == null) {
            QMonitor.recordOne("cross_coupon_new_service_pop_null");
            return ActionResult.fail(FailReasonEnum.RESULT_EMPTY);
        }

        CrossNewCouponService.ShowData showData = crossCoupon.getShowData();
        if (showData == null || CollectionUtils.isEmpty(showData.getCouponList())) {
            QMonitor.recordOne("cross_coupon_new_service_show_data_null");
            return ActionResult.fail(FailReasonEnum.RESULT_FAIL);
        }

        // 将券信息进行转换
        this.transformCouponList(showData.getCouponList(), actionContext);
        actionContext.getResourceContext().setCouponType(COUPON_TYPE_CROSS);
        return ActionResult.success();
    }


    private void transformCouponList(List<CrossNewCouponService.ShowDataCoupon> couponList, ActionContext actionContext) {
        List<AppletCouponBannerVo> collect = couponList.stream().map(s -> {
            AppletCouponBannerVo appletCouponBannerVo = new AppletCouponBannerVo();
            appletCouponBannerVo.setJumpUrl(s.getJumpUrl());
            appletCouponBannerVo.setIconImage(s.getIconUrl());
            appletCouponBannerVo.setType(Optional.ofNullable(COUPON_TYPE_MAP.get(s.getDiscountType())).orElse("0"));
            appletCouponBannerVo.setMaterialType("coupon");
            appletCouponBannerVo.setTitle(s.getDiscountText());
            appletCouponBannerVo.setTagTitle(s.getDiscountCorner());
            appletCouponBannerVo.setName(s.getDiscountMainTitle());
            appletCouponBannerVo.setDesc(s.getDiscountSubTitle());
            return appletCouponBannerVo;
        }).collect(Collectors.toList());

        AppletCouponBannerVo.fillBgImg(collect, actionContext.getStrategyConfig().getContentConfig());
        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(collect));
    }


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShowData {
        private String bannerType;
        private List<CrossNewCouponService.ShowDataCoupon> couponList;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShowDataCoupon {
        private String jumpUrl;
        private String crossType;
        private String couponCode;
        private String discountType;
        private String discountText;
        private String discountMainTitle;
        private String discountSubTitle;
        private String iconUrl;
        private String discountCorner;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CrossData {
        private CrossNewCouponService.ShowData showData;
    }


}
