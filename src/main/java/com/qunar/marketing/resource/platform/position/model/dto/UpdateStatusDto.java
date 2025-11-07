package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotNull;

/**
 * @author yunhe.wei
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStatusDto {

    @NotNull(message = "活动编码不能为空")
    @QParamModelProperty(name = "code", value = "活动编码")
    private String code;

    @NotNull(message = "活动版本不能为空")
    @QParamModelProperty(name = "version", value = "活动版本")
    private Integer version;

    @NotNull(message = "targetActivityStatusEnum:目标状态不能为空")
    @QParamModelProperty(name = "targetActivityStatusEnum", value = "目标状态")
    private ActivityStatusEnum targetActivityStatusEnum;

    @QParamModelProperty(name = "updateReason", value = "变更原因")
    private String updateReason;

    @QParamModelProperty(name = "updateStatus", value = "变更类型，1：资源位变更；2：活动变更")
    @Builder.Default
    private Integer updateStatus = 2;
}
