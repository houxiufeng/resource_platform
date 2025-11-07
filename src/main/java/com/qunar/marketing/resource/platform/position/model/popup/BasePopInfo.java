package com.qunar.marketing.resource.platform.position.model.popup;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BasePopInfo {
    private Integer popType;//弹框类型
    private Integer floatType;//浮标类型
    private String imageUrl;
    private String jumpUrl;
    private String activityId;
    private String businessType;
    private String resourceActivityCode;
}
