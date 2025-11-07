package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @Author huihui.yan
 * @Date 2024/11/20
 * @Description
 */
@Data
public class ResourceDetailResponse {

    @QParamModelProperty(name = "id", value = "主键id")
    private Long id;

    @QParamModelProperty(name = "biz", value = "业务线")
    private String biz;

    @QParamModelProperty(name = "bizDesc", value = "中文说明")
    private String bizDesc;

    @QParamModelProperty(name = "code", value = "资源位code")
    private String code;

    @QParamModelProperty(name = "name", value = "资源位名称")
    private String name;

    /**
     * 资源位状态，见枚举PositionStatusEnum
     */
    @QParamModelProperty(name = "status", value = "资源位状态")
    private Integer status;

    /**
     * 责任人，用分号分割
     */
    @QParamModelProperty(name = "responsiblePerson", value = "责任人，用分号分割")
    private String responsiblePerson;

    /**
     * 责任人，用分号分割
     */
    @QParamModelProperty(name = "defaultResponsiblePerson", value = "资源位管理员，包含默认负责人和资源位负责人")
    private Set<String> administrators;
    /**
     * 是否是资源组，1：资源组，0：不是资源组
     */
    @QParamModelProperty(name = "group", value = "是否是资源组，1：资源组，0：不是资源组")
    private String group;

    @QParamModelProperty(name = "groupResourceCodes", value = "资源组包含资源位的code")
    private List<ResourceCodeDto> groupResourceCodes;

    /**
     * 资源组背景图
     */
    @QParamModelProperty(name = "groupBackImage", value = "资源组背景图")
    private String groupBackImage;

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

    /**
     * 已上线活动（列表页用）
     */
    @QParamModelProperty(name = "onlineActivityMap", value = "已上线活动，活动code：版本号")
    private Map<String, String> onlineActivityMap;

    private List<ActivityVo> onlineActivityList;


    @QParamModelProperty(name = "creator", value = "创建人")
    private String creator;

    /**
     * 创建时间（列表页用）
     */
    @QParamModelProperty(name = "createTime", value = "创建时间")
    private Date createTime;


    @QParamModelProperty(name = "updateTime", value = "更新时间")
    private Date updateTime;

    @QParamModelProperty(name = "lastModifier", value = "更新人")
    private String lastModifier;

    @Data
    public static class ActivityVo {
        /**
         * 资源位code
         */
        private String code;

        /**
         * 资源位名称
         */
        private String name;

        /**
         * 版本
         */
        private Integer version;

        /**
         * 是否兜底
         */
        private int defaultFlag;
    }


}
