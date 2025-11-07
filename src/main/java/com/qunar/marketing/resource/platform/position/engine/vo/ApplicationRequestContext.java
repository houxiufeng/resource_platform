package com.qunar.marketing.resource.platform.position.engine.vo;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * 公共请求参数
 */
@Data
@NoArgsConstructor
public class ApplicationRequestContext extends CommonRequestContext {

    @QParamModelProperty(name = "uid", value = "设备id", required = false)
    private String uid;

    @QParamModelProperty(name = "bdSource", value = "来源", required = false)
    private String bdSource;

    @QParamModelProperty(name = "cParam", value = "c参")
    private String cParam;

    @QParamModelProperty(name = "bParam", value = "b参")
    private String bParam;

    @QParamModelProperty(name = "imageType", value = "图片类型")
    private String imageType;

    @QParamModelProperty(name = "departure", value = "出发地")
    private String departure;

    @QParamModelProperty(name = "arrival", value = "目的地")
    private String arrival;

    @QParamModelProperty(name = "keyword", value = "前端搜索词")
    private String keyword;
}
