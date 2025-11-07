package com.qunar.marketing.resource.platform.position.domain;

import lombok.*;

import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

/**
 * 历史活动策略
 */
@Data
@NoArgsConstructor
@Builder
@AllArgsConstructor
@Table(name = "tb_promote_activity_strategy_history")
public class PromoteActivityStrategyHistoryDomain {
    //数据库id
    @Id
    @GeneratedValue(generator = "JDBC")
    private Long id;
    //活动id
    private String activityCode;
    //活动版本
    private Integer activityVersion;
    //展示类型 DisplayTypeEnum
    private String displayType;
    //活动资源类型 ResourceTypeEnum
    private String staticType;
    //优先级
    private Integer priority;
    //轮播时间间隔
    private Integer rotationInterval;
    //背景图
    private String groupBackUpImage;
    //跳转类型 semi_floating | url
    private String jumpType;
    //跳转Url
    private String jumpUrl;
    // 素材配置
    private String contentConfig;
    // 人群配置
    private String crowdConfig;
    // 规则配置
    private String ruleConfig;
    // 行为配置
    private String actionConfig;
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
     * 创建人
     */
    private String creator;
    /**
     * 最后更新人
     */
    private String lastModifier;


}
