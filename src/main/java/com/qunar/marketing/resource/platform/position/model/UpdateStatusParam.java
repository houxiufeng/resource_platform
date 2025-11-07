package com.qunar.marketing.resource.platform.position.model;

import com.qunar.marketing.resource.platform.common.model.MoFangUser;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author yunhe.wei
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStatusParam {

    /**
     * 操作者信息
     */
    private MoFangUser moFangUser;

    /**
     * 变更类型，见枚举 StatusUpdateEnum
     */
    private Integer type = 2;

    /**
     * 资源位code/活动code
     */
    private String code;

    /**
     * 活动版本
     */
    private Integer version;

    /**
     * 状态变更原因
     */
    private String updateReason;

    /**
     * 活动状态
     */
    private ActivityStatusEnum activityStatusEnum;

    /**
     * 活动素材
     */
    private PromoteActivityHistoryDomain promoteActivityHistoryDomain;
}
