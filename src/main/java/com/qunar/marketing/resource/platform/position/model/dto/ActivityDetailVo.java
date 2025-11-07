package com.qunar.marketing.resource.platform.position.model.dto;


import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
public class ActivityDetailVo extends ActivityUpdateDto {
    /**
     * 状态
     */
    @QParamModelProperty(name = "status", value = "状态")
    private String status;
    /**
     * 数据库id
     */
    @QParamModelProperty(name = "id", value = "活动id")
    private Long id;

    /**
     * 更新时间
     */
    @QParamModelProperty(name = "updateTime", value = "更新时间")
    private Date updateTime;

    @QParamModelProperty(name = "createTime", value = "创建时间")
    private Date createTime;

    /**
     * 创建人
     */
    @QParamModelProperty(name = "creator", value = "最后创建人")
    private String creator;

    /**
     * 更新人
     */
    @QParamModelProperty(name = "lastModifier", value = "最后修改人")
    private String lastModifier;

    @QParamModelProperty(name = "whiteList", value = "白名单")
    private List<String> whiteList;

    @QParamModelProperty(name = "mockConditionConfig", value = "活动配置内容")
    private List<CrowdCondition> mockConditionConfig;
    /**
     * 流程id
     */
    private String processId;

    /**
     * 灰度值
     */
    private Integer grayRate;

    @QParamModelProperty(name = "expireTime", value = "有效期时间戳")
    private long expireTime;

    @QParamModelProperty(name = "defaultFlag", value = "是否兜底活动 0：非兜底活动  1：兜底活动")
    private int defaultFlag;

    /**
     * 是否允许“升级”、“回滚”。true：允许，false：不允许，按钮置灰
     */
    private boolean allowUr;

    /**
     * 是否允许用户在“查看”、“编辑”、“升级”时，跳转新版页面。true：允许，false：不允许
     */
    private boolean allowNew;

}
