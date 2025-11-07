package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ActivityVersionQueryParamDto {
    //活动编码
    @QParamModelProperty(name = "activityCode", value = "活动编码")
    private String activityCode;

    @QParamModelProperty(name = "version", value = "活动版本")
    private Integer version;


    @QParamModelProperty(name = "pageNum", value = "页码")
    private Integer pageNum = 1;
    @QParamModelProperty(name = "pageSize", value = "页面大小")
    private Integer pageSize = 10;

}
