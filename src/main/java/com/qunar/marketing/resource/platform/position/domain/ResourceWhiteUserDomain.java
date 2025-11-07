package com.qunar.marketing.resource.platform.position.domain;

import lombok.*;

import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

/**
 * 资源位白名单表
 * @author xiaokai.lin
 * @date 2024/3/7 11:25
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "tb_resource_white_user")
public class ResourceWhiteUserDomain {

    @Id
    @GeneratedValue(generator = "JDBC")
    private Long id;

    /**
     * 用户信息，uid/openId
     */
    private String userSeq;

    /**
     * 资源位code
     */
    private String resourceCode;

    /**
     * 活动code
     */
    private String activityCode;

    /**
     * 活动版本
     */
    private Integer activityVersion;

    /**
     * 展示形态，DisplayTypeEnum
     */
    private String displayType;

    /**
     * 内容类型，ResourceTypeEnum
     */
    private String staticContentType;

    /**
     * 素材内容，json格式
     */
    private String staticContent;

    /**
     * 策略配置，json格式
     */
    private String crowdConfig;

    /**
     * 规则策略，json格式
     */
    private String ruleConfig;

    /**
     * 背景图
     */
    private String groupBackUpImage;

    /**
     * 跳转类型
     */
    private String jumpType;

    /**
     * 跳转Url
     */
    private String jumpUrl;

    /**
     * 轮播间隔
     */
    private Integer rotationInterval;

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
}
