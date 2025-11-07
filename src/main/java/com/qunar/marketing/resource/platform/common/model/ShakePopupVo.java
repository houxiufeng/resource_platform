package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

@Data
public class ShakePopupVo {
    private String jumpUrl;
    private String lottieZip;
    private Integer width;
    private Integer height;
    private Integer waitTimeMill;
    private Integer timeoutMill;
}