package com.qunar.marketing.resource.platform.position.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import lombok.Data;

import java.util.List;

/**
 * @author yunhe.wei
 */
@Data
public class ResourceResult<T extends ContentCommonConfigVo> {

    /**
     * 资源位素材的结果
     */
    private List<?> sourceMaterial;

    /**
     * 是否是兜底
     */
    private Boolean backUp;

    /**
     * 素材类型
     */
    private CardTypeEnum type;

    /**
     * 轮播间隔
     */
    private Integer rotationInterval;

    /**
     * 背景图
     */
    private String groupBackUpImage;

    /**
     * 跳转类型
     */
    private String jumpType;
    /**
     * 跳转Url
     */
    private String jumpUrl;
    /**
     * 券类型
     */
    private String couponType;
    /**
     * 券相关信息
     */
    private CouponData couponData;

    /**
     * 用来排查问题，不做前端返回
     */
    private String posCode;
    /**
     * 活动编码
     */
    private String activityCode;
}
