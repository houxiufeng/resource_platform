package com.qunar.marketing.resource.platform.position.engine.vo;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import com.qunar.ucenter.model.api.UserDetail;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang.StringUtils;

import java.util.Optional;

@Data
@NoArgsConstructor
public class UserRequestContext {
    @QParamModelProperty(name = "userId", value = "用户id")
    private String userId;// 不同类型渠道来源会不同
    @QParamModelProperty(name = "userName", value = "用户名")
    private String userName;
    @QParamModelProperty(name = "resourcePosCode", value = "资源位编码")
    private String resourcePosCode;
    @QParamModelProperty(name = "uid", value = "设备id")
    private String uid;
    @QParamModelProperty(name = "uuid", value = "app会话id", required = false)
    private String uuid;
    @QParamModelProperty(name = "cParam", value = "cParam")
    private String cParam;
    @QParamModelProperty(name = "bParam", value = "bParam")
    private String bParam;
    /**
     * 微信版本控制
     */
    private String version;

    @QParamModelProperty(name = "bdSource", value = "渠道来源,小程序使用")
    private String bdSource;
    @QParamModelProperty(name = "openId", value = "开放id,小程序使用")
    private String openId;
    @QParamModelProperty(name = "biz", value = "业务线,小程序使用")
    private String biz;
    @QParamModelProperty(name = "pvTag", value = "PV标识，小程序使用")
    private String pvTag;
    @QParamModelProperty(name = "imageType", value = "图片类型")
    private String imageType;
    @QParamModelProperty(name = "departure", value = "出发地")
    private String departure;
    @QParamModelProperty(name = "arrival", value = "目的地")
    private String arrival;
    @QParamModelProperty(name = "lgt", value = "维度")
    private String lat;

    @QParamModelProperty(name = "lat", value = "经度")
    private String lgt;

    @QParamModelProperty(name = "keyword", value = "前端搜索词")
    private String keyword;

    /**
     * true：白名单用户
     */
    private boolean whiteUser;

    /**
     * 用户是否切换了wx端Tab页（true：用户切换了tab页）
     */
    private boolean chooseTab;

    /**
     * 活动id（bizTabPop：业务线tab页弹窗、homePageBanner：首页楼层腰卡...）
     */
    private String activityId;


    /**
     * 获取用户标识，优先级为userId、uid、openId、userName
     */
    public String getUserIdentifierId() {
        String resultId = null;
        if (StringUtils.isNotBlank(this.getUserId())) {
            resultId = this.getUserId();
        } else if (StringUtils.isNotBlank(this.getUid())) {
            resultId = this.getUid();
        } else if (StringUtils.isNotBlank(this.getOpenId())) {
            resultId = this.getOpenId();
        }
        return resultId;
    }

    public void setUserNameAndUserId(UserDetail userDetail) {
        if (userDetail != null) {
            this.setUserName(userDetail.getUsername());
            this.setUserId(String.valueOf(userDetail.getUid()));
        }
    }

    /**
     * 获取灰度线上分流标识
     */
    public String getDiversionIdentification() {
        // app用uid分流，小程序用openID 分流 如果都为空则走线上配置。
        return Optional.ofNullable(this.getUid()).orElse(this.getOpenId());
    }

    /**
     * 获取白名单标识  优先级 用户ID，用户名，uid，openID
     */
    public String getWhiteListIdentification() {
        if(StringUtils.isNotBlank(this.getUserId())){
            return this.getUserId();
        }
        if(StringUtils.isNotBlank(this.getUserName())){
            return this.getUserName();
        }
        if(StringUtils.isNotBlank(this.getUid())){
            return this.getUid();
        }
        if(StringUtils.isNotBlank(this.getOpenId())){
            return this.getOpenId();
        }
        return null;
    }
}
