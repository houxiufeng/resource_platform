package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import org.hibernate.validator.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;

import java.util.Date;
import java.util.List;

/**
 * 更新资源位dto
 *
 * @author yunhe.wei
 */
@Data
public class ResourceUpdateDto {

    /**
     * 资源位id
     */
    @QParamModelProperty(name = "id", value = "资源位id")
    private Long id;
    /**
     * 责任人，用分号分割
     */
    @NotBlank(message="负责人不能为空")
    @QParamModelProperty(name = "responsiblePerson", value = "责任人，用分号分割")
    private String responsiblePerson;

    /**
     * 是否是资源组，1：资源组，0：不是资源组
     */
    @NotBlank(message="是否资源位组不能为空")
    @QParamModelProperty(name = "group", value = "是否是资源组，1：资源组，0：不是资源组")
    private String group;

    /**
     * 资源组背景图
     */
    @URL
    @QParamModelProperty(name = "groupBackImage", value = "资源组背景图")
    private String groupBackImage;

    /**
     * 资源组包含资源位的code
     */
    @QParamModelProperty(name = "groupResourceCodes", value = "资源组包含资源位的code")
    private List<String> groupResourceCodes;

    /**
     * 是否需要兜底策略，1：需要，0：不需要
     */
    @QParamModelProperty(name = "needBackupResource", value = "是否需要兜底策略，1：需要，0：不需要")
    private String needBackupResource;

    /**
     * 兜底策略的内容类型，见枚举ResourceTypeEnum
     */
    @QParamModelProperty(name = "backupContentType", value = "兜底策略的内容类型，fourGraphOneText：四图一文，singleGraph：单图")
    private String backupContentType;

    /**
     * 兜底配置（大json）
     */
    @QParamModelProperty(name = "backupConfigContent", value = "兜底配置内容（大json）")
    private String backupConfigContent;

    /**
     * 资源位类型，见枚举ResourcePopEnum，type为pop展示参数pv\day\count
     */
    @QParamModelProperty(name = "type", value = "资源位类型，type为pop展示参数pv、day、count")
    private String type;

    /**
     * 一次PV展示几次
     */
    @QParamModelProperty(name = "pvCount", value = "一次PV展示几次")
    private Integer pvCount;

    /**
     * 几天展示几次
     */
    @QParamModelProperty(name = "day", value = "几天展示几次")
    private Integer day;

    /**
     * 几天展示几次
     */
    @QParamModelProperty(name = "count", value = "几天展示几次")
    private Integer count;

    @QParamModelProperty(name = "updateTime", value = "更新时间")
    private Date updateTime;

    @QParamModelProperty(name = "lastModifier", value = "更新人")
    private String lastModifier;

}
