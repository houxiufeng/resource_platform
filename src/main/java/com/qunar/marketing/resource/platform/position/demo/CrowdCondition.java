package com.qunar.marketing.resource.platform.position.demo;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CrowdCondition {

    private String name;

    private String rel;

    private List<CrowdCondition> crowdConditions;

    @QParamModelProperty(name = "code", value = "条件编码")
    private String code;

    @QParamModelProperty(name = "configKey", value = "配置项key")
    private String configKey;

    @QParamModelProperty(name = "value", value = "条件值")
    private String value;

    // 数据库存储使用
    private ConditionConfig conditionConfig;

    public void addCondition(CrowdCondition crowdCondition) {
        if (crowdConditions == null) {
            this.crowdConditions = new ArrayList<>();
        }
        this.crowdConditions.add(crowdCondition);
    }
}
