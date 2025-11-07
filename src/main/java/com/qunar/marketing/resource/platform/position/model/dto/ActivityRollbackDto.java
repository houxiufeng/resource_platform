package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 回滚活动到指定版本
 * */
@Data
@NoArgsConstructor
public class ActivityRollbackDto  {

    @QParamModelProperty(name = "code", value = "活动编码")
    private String code;

    @QParamModelProperty(name = "version", value = "版本")
    private Integer version;


}
