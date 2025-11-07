package com.qunar.marketing.resource.platform.position.model.dto;


import com.alibaba.fastjson.JSONArray;
import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;
import java.util.Set;

@Data
@NoArgsConstructor
public class ActivityUpdateDto {

    /**
     * 场景类型,必填，枚举列表见： ActivityMngSceneTypeEnum
     */
    @QParamModelProperty(name = "sceneType", value = "NEW_CRETE(\"NEW_CRETE\", \"新建\"),\n" +
            "    DRAFT_SAVE(\"DRAFT_SAVE\", \"草稿暂存\"),\n" +
            "    SUBMIT(\"SUBMIT\", \"提交\"),\n" +
            "    UPGRADE(\"UPGRADE\", \"升级\"),")
    private String sceneType;

    /**
     * 活动版本 , 选填。 如果升级的话，那么就是新建的.
     */
    @QParamModelProperty(name = "version", value = "活动版本")
    private Integer version;
    /**
     * 当前版本引用的版本号
     */
    @QParamModelProperty(name = "preVersion", value = "前置活动的版本；活动升级时，必传.")
    private Integer preVersion;
    /**
     * 资源位code
     */
    @QParamModelProperty(name = "resourceCode", value = "资源位code")
    private String resourceCode;
    /**
     * 资源位名称
     */
    @QParamModelProperty(name = "resourceName", value = "资源位名称")
    private String resourceName;
    /**
     * 策略信息
     */
    @QParamModelProperty(name = "strategyUpdateDtos", value = "活动策略")
    private List<ActivityStrategyUpdateDto> strategyUpdateDtos;
    /**
     * 开始时间
     */
    @QParamModelProperty(name = "startTime", value = "开始时间")
    private Date startTime;
    /**
     * 结束时间
     */
    @QParamModelProperty(name = "endTime", value = "结束时间")
    private Date endTime;

    /**
     * 活动资源类型 ResourceTypeEnum
     */
    @QParamModelProperty(name = "staticContentType", value = "内容类型")
    private String staticContentType;
    /**
     * 展示类型 DisplayTypeEnum
     */
    @QParamModelProperty(name = "displayType", value = "展示形态")
    private String displayType;
    /**
     * 素材池
     */
    @QParamModelProperty(name = "activityMaterials", value = "素材池")
    private JSONArray activityMaterials;

    /**
     * 活动名称
     */
    @QParamModelProperty(name = "name", value = "活动名称")
    private String name;

    /**
     * 活动编码
     */
    @QParamModelProperty(name = "code", value = "活动编码")
    private String code;

    /**
     * 优先级
     */
    @QParamModelProperty(name = "priority", value = "优先级")
    private Integer priority;

    /**
     * 活动负责人
     */
    @QParamModelProperty(name = "responsiblePerson", value = "活动负责人")
    private List<String> responsiblePerson;

    /**
     * 活动兜底负责人
     */
    @QParamModelProperty(name = "administrators", value = "活动默认负责人")
    private Set<String> administrators;

    /**
     * 1 自动化创建 0 手动创建
     * */
    private int automatic;

}
