package com.qunar.marketing.resource.platform.position.engine.vo;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 公共请求参数
 */
@Data
@NoArgsConstructor
public class PublicRequestContext extends CommonRequestContext {

    @QParamModelProperty(name = "cParam", value = "c参")
    private String cParam;

    @QParamModelProperty(name = "bParam", value = "b参")
    private String bParam;

    @QParamModelProperty(name = "uid", value = "设备id", required = false)
    private String uid;

}
