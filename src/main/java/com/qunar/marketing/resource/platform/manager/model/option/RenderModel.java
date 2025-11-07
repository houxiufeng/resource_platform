package com.qunar.marketing.resource.platform.manager.model.option;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author xiaokai.lin
 * @date 2025/1/16 16:12
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RenderModel {

    /**
     * 渲染组件类型
     */
    private String configType;

    /**
     * 渲染组件标识
     */
    private String configKey;

    /**
     * 渲染组件描述
     */
    private String configDesc;

    /**
     * 输入框的单位
     */
    private String unit;

    /**
     * 输入框中的提示文案
     */
    private String outerDesc;

    /**
     * 输入框外的提示文案
     */
    private String innerDesc;

    /**
     * 请求url
     */
    private String requestUrl;

    /**
     * 请求透传参数
     */
    private String param;

    /**
     * 选项字段名，示例：identityList、appletVersionList、adrVersionList、iosVersionList
     */
    private String optionField;

    /**
     * 逻辑运算符
     */
    private List<LabelModel> operator;

    /**
     * 下拉框选项
     */
    private List<LabelModel> options;
}
