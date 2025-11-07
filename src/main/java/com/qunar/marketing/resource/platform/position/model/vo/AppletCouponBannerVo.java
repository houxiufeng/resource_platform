package com.qunar.marketing.resource.platform.position.model.vo;

import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.JavaType;
import com.qunar.market.util.JsonUtils;
import lombok.Data;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.List;

/**
 * 小程序券banner
 * @author xiaokai.lin
 * @date 2024/4/19 12:22
 */
@Data
public class AppletCouponBannerVo extends ContentCommonConfigVo {

    /**
     * 角标文案
     */
    private String tagTitle;

    /**
     * 标题文案
     */
    private String title;

    /**
     * 金额类型
     */
    private String type;

    /**
     * 优惠券描述
     */
    private String desc;

    /**
     * 优惠券名臣
     */
    private String name;

    /**
     * icon图片地址
     */
    private String iconImage;
    /**
     * 底图
     */
    private String frameImg;

    /**
     * 素材类型，coupon：券；resource：素材
     */
    private String materialType = "resource";

    /**
     * 截止时间（ms）
     */
    private Long endDate;

    /**
     * 业务线描述
     */
    private String bizDesc;
    /**
     * 券背景图
     */
    private String bgImg;
    /**
     * 券宽度
     */
    private Integer width;
    /**
     * 券高度
     */
    private Integer height;
    /**
     * 查看更多图片
     */
    private String moreSizeImg;

    /**
     * app跳转链接
     */
    private String appUrl;

    /**
     * touch跳转链接
     */
    private String touchUrl;

    /**
     * 微信小程序跳转链接
     */
    private String wxMiniUrl;

    /**
     * 手q小程序跳转URL
     */
    private String qqMiniUrl;

    public boolean allEmptyRecord() {
        return StringUtils.isAllBlank(tagTitle, title, type, desc, name, iconImage);
    }

    /**
     * 根据券数量动态填充券背景图
     */
    public static void fillBgImg(List<AppletCouponBannerVo> appletCouponBannerVos, String contentConfig) {
        if (CollectionUtils.isEmpty(appletCouponBannerVos)) {
            return;
        }
        JavaType javaType = JsonUtils.buildCollectionType(List.class, JSONObject.class);
        List<JSONObject> jsonObjectList = JsonUtils.fromJson(contentConfig, javaType);
        if (CollectionUtils.isEmpty(jsonObjectList)) {
            return;
        }
        JSONObject jsonObject = jsonObjectList.get(0);
        int size = appletCouponBannerVos.size();
        if (size == 1) {
            fillBgInfo(appletCouponBannerVos, jsonObject, "oneSizeCouponBgImg", "oneSizeWidth", "oneSizeHeight");
        } else if (size == 2) {
            fillBgInfo(appletCouponBannerVos, jsonObject, "twoSizeCouponBgImg", "twoSizeWidth", "twoSizeHeight");
        } else if (size == 3) {
            fillBgInfo(appletCouponBannerVos, jsonObject, "threeSizeCouponBgImg", "threeSizeWidth", "threeSizeHeight");
        } else {
            fillBgInfo(appletCouponBannerVos, jsonObject, "moreSizeCouponBgImg", "moreSizeWidth", "moreSizeHeight");
            //如果券>=4个，需要再填充【更多图片】内容到最后一张券信息里面
            AppletCouponBannerVo lastOne = appletCouponBannerVos.get(size - 1);
            lastOne.setMoreSizeImg(jsonObject.getString("moreSizeImg"));
        }

    }

    /**
     *
     * @param appletCouponBannerVos
     * @param jsonObject
     * @param bgImgKey
     * @param widthKey
     * @param heightKey
     */

    private static void fillBgInfo(List<AppletCouponBannerVo> appletCouponBannerVos, JSONObject jsonObject, String bgImgKey, String widthKey, String heightKey) {
        appletCouponBannerVos.stream().forEach(appletCouponBannerVo -> {
            appletCouponBannerVo.setBgImg(StringUtils.defaultIfBlank(jsonObject.getString(bgImgKey), jsonObject.getString("bgImg")));
            appletCouponBannerVo.setWidth(jsonObject.getInteger(widthKey));
            appletCouponBannerVo.setHeight(jsonObject.getInteger(heightKey));
        });
    }

}
