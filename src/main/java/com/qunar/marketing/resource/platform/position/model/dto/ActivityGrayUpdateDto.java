package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class ActivityGrayUpdateDto {

    /**
     * 活动编码
     * */
    @QParamModelProperty(name = "activityCode", value = "活动编码")
    private String activityCode;
    /**
     * 活动版本
     * */
    @QParamModelProperty(name = "version", value = "活动版本")
    private Integer version;
    /**
     * 灰度值
     * */
    @QParamModelProperty(name = "rate", value = "灰度值， 正整数")
    private Integer rate;
}
