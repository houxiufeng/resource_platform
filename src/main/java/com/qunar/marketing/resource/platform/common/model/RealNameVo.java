package com.qunar.marketing.resource.platform.common.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.qunar.base.meerkat.util.DateUtil;
import lombok.Data;

import java.util.Date;

@Data
public class RealNameVo {
    private String certifyChannel;
    private Integer pwdType;
    private boolean certificated;
    private String identityCodePub;
    private String mobile;
    private String source;
    private Integer userId;
    private String areaCode;
    private Integer realAuthRank;
    private boolean identified;
    private String identityType;
    private String userMobile;
    private String loginName;
    private String name;
    private boolean pwdActived;
    @JsonFormat(pattern = DateUtil.PATTERN_YYYY_MM_DD_HH_MM_SS)
    private Date certifyTime;
    private Integer status;
}