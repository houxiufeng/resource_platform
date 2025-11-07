package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ActivityWhiteListConfigDto {
    @QParamModelProperty(name = "activityCode", value = "活动编码")
    private String activityCode;
    @QParamModelProperty(name = "version", value = "活动版本")
    private Integer version;
    @QParamModelProperty(name = "whiteList", value = "白名单")
    private List<String> whiteList;
    @QParamModelProperty(name = "mockConditionConfig", value = "活动配置内容")
    private List<CrowdCondition> mockConditionConfig;


}
