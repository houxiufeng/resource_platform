package com.qunar.marketing.resource.platform.position.model.vo;

import com.qunar.marketing.resource.platform.common.model.CouponData;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ContentCommonConfigVo {

    private Long id;

    /**
     * 素材名称
     */
    private String materialName;

    /**
     * 前端券码
     */
    private String couponCode;

    /**
     * 前端券url
     */
    private String frontCouponUrl;

    /**
     * 券相关信息
     */
    private CouponData couponData;

    /**
     * 素材ID
     */
    private String sourceMaterialId;

    /**
     * 跳转url
     */
    private String jumpUrl;

    private String materialType;

    private String city;

}
