package com.qunar.marketing.resource.platform.position.model;

import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class ContentConfigVo {

    /**
     * 内容类型 --- 一图一文  四图一文
     */
    private String contentType;

    private String contentConfig;
    /**
     * 活动类型 --发券
     */
    private String activityType;

    private String activityConfig;
}
