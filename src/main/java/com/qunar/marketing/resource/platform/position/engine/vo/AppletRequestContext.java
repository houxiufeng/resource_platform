package com.qunar.marketing.resource.platform.position.engine.vo;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class AppletRequestContext extends CommonRequestContext {

    @QParamModelProperty(name = "bdSource", value = "渠道来源,小程序使用")
    private String bdSource;

    @QParamModelProperty(name = "biz", value = "业务线,小程序使用")
    private String biz;

    @QParamModelProperty(name = "openId", value = "开放id", required = false)
    private String openId;

    @QParamModelProperty(name = "pvTag", value = "PV标识，小程序使用")
    private String pvTag;
    /**
     * 微信版本控制
     */
    private String version;

    @QParamModelProperty(name = "lgt", value = "维度")
    private String lat;

    @QParamModelProperty(name = "lat", value = "经度")
    private String lgt;

    /**
     * 用户是否切换了wx端Tab页（true：用户切换了tab页）
     */
    private boolean chooseTab;

    /**
     * 活动id（bizTabPop：业务线tab页弹窗、homePageBanner：首页楼层腰卡...）
     */
    private String activityId;

    /**
     * c参
     */
    private String cParam;

}
