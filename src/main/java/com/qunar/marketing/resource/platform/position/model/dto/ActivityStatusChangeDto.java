package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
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
public class ActivityStatusChangeDto {
    /**
     * 活动ID
     */
    @NotNull(message = "活动编码不能为空")
    @QParamModelProperty(name = "code", value = "活动编码")
    private String code;
    @NotNull(message = "活动版本不能为空")
    @QParamModelProperty(name = "version", value = "活动版本")
    private Integer version;
    /**
     * 变更原因
     */
    String updateReason;
}
