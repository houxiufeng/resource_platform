package com.qunar.marketing.resource.platform.position.model.vo;

import com.qunar.marketing.resource.platform.common.enums.BdSourceEnum;
import lombok.Data;
import javax.validation.constraints.NotNull;

/**
 * @author yunhe.wei
 */
@Data
public class AppResourceVo {
    /**
     * 来源 BdSourceEnum
     */
    @NotNull(message = "bdSource不能为空")
    BdSourceEnum bdSource;
}
