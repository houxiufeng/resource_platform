package com.qunar.marketing.resource.platform.engine.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 11:44
 * @Description
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionExtractor {

    /**
     * 提取器类名
     */
    private String extractorName;

    /**
     * 接口返回值
     */
    private Object result;

}
