package com.qunar.marketing.resource.platform.position.model.dto;

import lombok.Data;

/**
 * 撤销审核参数
 * @author xiaokai.lin
 * @date 2024/9/6 18:34
 */
@Data
public class RevokeAuditDto {

    /**
     * 资源位code
     */
    private String resourceCode;

    /**
     * 活动code
     */
    private String activityCode;

    /**
     * 活动版本
     */
    private String version;

    /**
     * OA流水号
     */
    private String processId;
}
