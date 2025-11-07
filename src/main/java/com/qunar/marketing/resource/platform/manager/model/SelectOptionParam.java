package com.qunar.marketing.resource.platform.manager.model;

import lombok.Data;

/**
 * 获取下拉框参数
 * @author xiaokai.lin
 * @date 2025/1/17 14:55
 */
@Data
public class SelectOptionParam {

    /**
     * 下拉框类型，见枚举OptionTypeEnum
     */
    private String type;

    /**
     * 输入框的值
     */
    private String value;

    /**
     * 资源位code
     */
    private String resourceCode;

    /**
     * 静态内容类型
     */
    private String staticContentType;
}
