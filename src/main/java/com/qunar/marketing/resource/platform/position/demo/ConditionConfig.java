package com.qunar.marketing.resource.platform.position.demo;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ConditionConfig {
    @QParamModelProperty(name = "value1", value = "条件值1")
    private String value1;
    @QParamModelProperty(name = "value2", value = "条件值2")
    private String value2;
    @QParamModelProperty(name = "value3", value = "条件值3")
    private String value3;
    @QParamModelProperty(name = "value4", value = "条件值4")
    private String value4;
}
