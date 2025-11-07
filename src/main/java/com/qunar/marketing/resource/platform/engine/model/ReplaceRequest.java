package com.qunar.marketing.resource.platform.engine.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2025/1/8 16:32
 * @Description 替换策略请求参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplaceRequest {

    private List<String> fieldList;

    private List<String> frameList;

    private ActionContext actionContext;

}
