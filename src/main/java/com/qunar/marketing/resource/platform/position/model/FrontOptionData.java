package com.qunar.marketing.resource.platform.position.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FrontOptionData {
    /**
     * 字段名称
     */
    private String value;

    /**
     * 标题
     */
    private String label;
}
