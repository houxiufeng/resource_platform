package com.qunar.marketing.resource.platform.position.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class KingKongCommonData extends KingKongData{
    /**
     * 标题图
     */
    private String titleUrl;
    /**
     * 标题
     */
    private String titleText;
    /**
     * 城市
     */
    private String city;
    /**
     * 角标
     */
    private String rightBottomUrl;
    /**
     * 标签
     */
    private String markerText;
    /**
     * 跳转链接
     */
    private String jumpUrl;
    /**
     * 活动id
     */
    private String resourceActivityCode;
    /**
     * 左城市，一般指出发地城市
     */
    private String leftCity;
    /**
     * 右城市，一般指目的地城市
     */
    private String rightCity;
}
