package com.qunar.marketing.resource.platform.position.model.dto;


import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ActivityListQueryParamDto {

    @QParamModelProperty(name = "resourcePositionCode", value = "资源位编码")
    private String resourcePositionCode;
    @QParamModelProperty(name = "code", value = "活动编码")
    private String code;
    @QParamModelProperty(name = "name", value = "活动名称")
    private String name;
    @QParamModelProperty(name = "pageNum", value = "页码")
    private Integer pageNum = 1;
    @QParamModelProperty(name = "pageSize", value = "页面大小")
    private Integer pageSize = 10;

}
