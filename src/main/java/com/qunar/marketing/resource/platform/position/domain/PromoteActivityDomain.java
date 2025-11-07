package com.qunar.marketing.resource.platform.position.domain;


import lombok.*;

import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

/**
 * 主活动信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "tb_promote_activity")
public class PromoteActivityDomain {
    /**
     * 主键ID
     */
    @Id
    @GeneratedValue(generator = "JDBC")
    private Long id;
    /**
     * 活动名称
     */
    private String name;
    /**
     * 活动编码 唯一性检验
     */
    private String code;
    /**
     * 优先级 越小越靠前
     */
    private Integer priority;
    /**
     * 资源编码
     */
    private String resourceCode;
    /**
     * 责任人
     */
    private String responsiblePerson;

    /**
     * 创建人
     */
    private String creator;

    /**
     * 最后一次编辑人
     */
    private String lastModifier;

    /**
     * 是否兜底资源位 0：非兜底 1：兜底
     */
    private Integer defaultFlag;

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
