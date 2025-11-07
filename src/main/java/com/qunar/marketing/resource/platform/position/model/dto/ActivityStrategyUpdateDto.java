package com.qunar.marketing.resource.platform.position.model.dto;


import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import com.qunar.marketing.resource.platform.position.demo.ActionExpression;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.RuleExpression;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ActivityStrategyUpdateDto {

    private Long id;

    @QParamModelProperty(name = "displayType", value = "展示形态")
    private String displayType;

    @QParamModelProperty(name = "staticContentType", value = "静态内容类型")
    private String staticContentType;

    @QParamModelProperty(name = "staticContent", value = "静态内容配置")
    private List<String> staticContent;

    @QParamModelProperty(name = "crowdCondition", value = "人群条件")
    private CrowdCondition crowdCondition;

    @QParamModelProperty(name = "ruleExpression", value = "规则配置")
    private RuleExpression ruleExpression;

    @QParamModelProperty(name = "actionExpression", value = "行为配置")
    private List<ActionExpression> actionExpression;

    @QParamModelProperty(name = "priority", value = "优先级")
    private Integer priority;

    @QParamModelProperty(name = "rotationInterval", value = "轮播时间间隔")
    private Integer rotationInterval;

    @QParamModelProperty(name = "groupBackUpImage", value = "背景图")
    private String groupBackUpImage;

    @QParamModelProperty(name = "jumpType", value = "跳转type")
    private String jumpType;

    @QParamModelProperty(name = "jumpUrl", value = "跳转url")
    private String jumpUrl;
}
