package com.qunar.marketing.resource.platform.position.domain;

import lombok.*;

import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

/**
 * 资源位配置表
 *
 * @author yunhe.wei
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "tb_resource_position")
public class ResourcePositionDomain {

    @Id
    @GeneratedValue(generator = "JDBC")
    private Long id;

    /**
     * 所属业务线
     */
    private String biz;

    /**
     * 资源位名称
     */
    private String name;

    /**
     * 资源位code
     */
    private String code;

    /**
     * 责任人，用分号分割
     */
    private String responsiblePerson;

    /**
     * 资源位类型，PositionTypeEnum
     */
    private String isGroup;

    /**
     * 资源组背景图
     */
    private String groupBackImage;

    /**
     * 资源组包含资源位的code
     */
    private String groupResourceCodes;

    /**
     * 是否需要兜底策略，1：需要，0：不需要
     */
    private String needBackupResource;

    /**
     * 兜底策略的内容类型，见枚举ResourceTypeEnum
     */
    private String backupContentType;

    /**
     * 兜底配置，大json
     */
    private String backupConfigContent;

    /**
     * 弹窗类型，见枚举ResourcePopEnum
     */
    private String type;

    /**
     * 一次PV展示几次
     */
    private Integer pvCount;

    /**
     * 几天展示几次
     */
    private Integer day;

    /**
     * 几天展示几次
     */
    private Integer count;

    /**
     * 创建人
     */
    private String creator;

    /**
     * 最后一次编辑人
     */
    private String lastModifier;

    /**
     * 创建时间
     */
    @EqualsAndHashCode.Exclude
    private Date createTime;

    /**
     * 更新时间
     */
    @EqualsAndHashCode.Exclude
    private Date updateTime;

    /**
     * 资源位状态，见枚举PositionStatusEnum
     */
    private Integer status;

    /**
     * OA审核流水号
     */
    private String processId;
}
