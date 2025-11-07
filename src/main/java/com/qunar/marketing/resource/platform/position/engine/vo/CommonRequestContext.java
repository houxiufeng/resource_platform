package com.qunar.marketing.resource.platform.position.engine.vo;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.NotBlank;

@Data
@NoArgsConstructor
public class CommonRequestContext {

    @QParamModelProperty(name = "resourcePosCode", value = "资源位id")
    @NotBlank(message = "resourcePosCode不能为空")
    private String resourcePosCode;

    @QParamModelProperty(name = "userId", value = "用户id", required = false)
    private String userId;

    @QParamModelProperty(name = "userName", value = "用户名", required = false)
    private String userName;




}
