package com.qunar.marketing.resource.platform.position.model;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import com.qunar.marketing.resource.platform.position.model.dto.ActivityUpdateDto;
import lombok.Data;

/**
 * 白名单参数
 * @author xiaokai.lin
 * @date 2024/3/7 11:22
 */
@Data
public class WhiteUserParam extends ActivityUpdateDto {

    /**
     * 用户设别号，uid/openId
     */
    @QParamModelProperty(name = "userSeq", value = "用户设别号，uid/openId")
    private String userSeq;

    /**
     * 白名单策略索引
     */
    @QParamModelProperty(name = "whiteIndex", value = "白名单策略索引")
    private Integer whiteIndex;

    /**
     * 最新版本号
     */
    @QParamModelProperty(name = "newVersion", value = "最新版本号")
    private Integer newVersion;
}
