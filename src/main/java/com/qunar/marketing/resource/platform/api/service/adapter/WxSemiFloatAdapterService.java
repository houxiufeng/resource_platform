package com.qunar.marketing.resource.platform.api.service.adapter;

import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.model.BaseDataVO;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.AppletBizEnum;
import com.qunar.marketing.resource.platform.position.model.vo.AppletCouponBannerVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * @Author zichengc.li
 * @Date 2025/1/24 16:05
 * @Description
 */
@Slf4j
@Service("WxSemiFloatAdapterService")
public class WxSemiFloatAdapterService implements ResultAdapterService {

    /**
     * 排行榜位code
     */
    @QMapConfig(value = "resource.properties", key = "semiFloatCouponResCode", defaultValue = "semi_float_coupon")
    private static String SEMI_FLOAT_COUPON_RES_CODE;
    @QMapConfig(value = "resource.properties", key = "semiFloatEquityResCode", defaultValue = "semi_float_equity")
    private static String SEMI_FLOAT_EQUITY_RES_CODE;
    @QMapConfig(value = "resource.properties", key = "semiFloatTemplateResCode", defaultValue = "semi_float_template")
    private static String SEMI_FLOAT_TEMPLATE_RES_CODE;
    /**
     * 自定义拓展字段，防止以后有拓展需求
     */
    @QMapConfig(value = "resource.properties", key = "equityNames")
    public static Set<String> customNames;
    private static final String NAME = "name";
    private static final String EQUITY_URL = "equityUrl";
    private static final String GROUP_BACK_GROUND_IMG = "groupBackgroundImg";
    private static final String COUPON_BACK_GROUND_IMG = "couponBackgroundImg";
    private static final String EQUITY_BACK_GROUND_IMG = "equityBackgroundImg";
    private static final String FRAME_IMG = "frameImg";
    /**
     * 活动说明
     */
    private static final String DESCRIPTION = "description";


    @Override
    public BaseDataVO adapter(UserRequestContext userRequestContext, ResourceGroupResult resourceGroupResult) {
        if (CollectionUtils.isEmpty(resourceGroupResult.getResources())) {
            return null;
        }
        WxSemiFloatAdapterService.WxSemiFloatResult result = new WxSemiFloatAdapterService.WxSemiFloatResult();
        buildResult(result, resourceGroupResult.getResources());
        return result;
    }


    @SuppressWarnings("unchecked")
    private void buildResult(WxSemiFloatAdapterService.WxSemiFloatResult result, List<ResourceResult> resourceResults) {
        //先把模版信息提取出来，包括最外层背景图，券背景图，权益背景图，券底图, 活动说明
        JSONObject templateJson = resourceResults.stream()
                .filter(resourceResult -> SEMI_FLOAT_TEMPLATE_RES_CODE.equals(resourceResult.getPosCode()))
                .findFirst()
                .map(x -> (List<JSONObject>) x.getSourceMaterial())
                .map(x -> x.get(0))
                .orElse(new JSONObject());

        result.setGroupBackgroundImg(templateJson.getString(GROUP_BACK_GROUND_IMG));
        result.setActivityNote(templateJson.getString(DESCRIPTION));
        resourceResults.stream().filter(resourceResult -> SEMI_FLOAT_COUPON_RES_CODE.equals(resourceResult.getPosCode())).findFirst().ifPresent(resourceResult -> {
            if (CollectionUtils.isNotEmpty(resourceResult.getSourceMaterial())) {
                JavaType javaType = JsonUtils.buildCollectionType(List.class, AppletCouponBannerVo.class);
                List<AppletCouponBannerVo> appletCouponBannerVos = JsonUtils.fromJson(JsonUtils.toJson(resourceResult.getSourceMaterial()), javaType);
                result.setCustomCoupons(appletCouponBannerVos);
            }
            Optional.ofNullable(resourceResult.getCouponData()).ifPresent(couponData -> couponData.setFrameImg(templateJson.getString(FRAME_IMG)));
            result.setCouponInfo(resourceResult.getCouponData());
            result.setCouponBackgroundImg(templateJson.getString(COUPON_BACK_GROUND_IMG));
        });

        resourceResults.stream().filter(x -> SEMI_FLOAT_EQUITY_RES_CODE.equals(x.getPosCode())).findFirst().ifPresent(resourceResult -> {
            List<JSONObject> jsonObjectList = resourceResult.getSourceMaterial();
            if (CollectionUtils.isEmpty(jsonObjectList)) {
                return;
            }
            result.setEquityBackgroundImg(templateJson.getString(EQUITY_BACK_GROUND_IMG));
            jsonObjectList.stream().filter(x -> isEquity(x.getString(NAME))).forEach(equityUrl -> {
                result.addBizEquity(new WxSemiFloatAdapterService.BizEquity(equityUrl.getString(NAME), equityUrl.getString(EQUITY_URL)));
            });

        });

    }


    /**
     * 判断是否权益url
     *
     * @param value
     * @return
     */
    private boolean isEquity(String value) {
        return Arrays.stream(AppletBizEnum.values()).anyMatch(x -> x.name().equalsIgnoreCase(value)) || customNames.contains(value);
    }



    @Data
    @AllArgsConstructor
    private static class BizEquity {
        /**
         * 业务线
         */
        String biz;
        /**
         * 权益图片url
         */
        String equityPictureUrl;
    }


    @Data
    @EqualsAndHashCode(callSuper = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private static class WxSemiFloatResult extends BaseDataVO {
        /**
         * 活动说明
         */
        String activityNote;
        /**
         * 权益列表
         */
        List<WxSemiFloatAdapterService.BizEquity> bizEquityList;
        /**
         * 券信息
         */
        CouponData couponInfo;
        /**
         * 自定义的券，用户录入，作为拓展
         */
        List<AppletCouponBannerVo> customCoupons;
        //最外层背景图
        String groupBackgroundImg;
        //券模块背景图
        String couponBackgroundImg;
        //权益模块背景图
        String equityBackgroundImg;


        void addBizEquity(WxSemiFloatAdapterService.BizEquity bizEquity) {
            if (bizEquityList == null) {
                bizEquityList = Lists.newArrayList();
            }
            bizEquityList.add(bizEquity);
        }
    }


}
