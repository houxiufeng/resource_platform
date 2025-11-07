package com.qunar.marketing.resource.platform.position.domain;

import lombok.*;

import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

/**
 * 活动历史记录信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "tb_activity_material")
public class ActivityMaterialDomain {
    @Id
    @GeneratedValue(generator = "JDBC")
    @EqualsAndHashCode.Exclude
    private Long id;
    /**
     * 素材名
     */
    @EqualsAndHashCode.Exclude
    private String name;
    /**
     * 素材内容json
     */
    private String content;
    /**
     * 所属资源位编码
     */
    private String resourceCode;
    /**
     * 活动code
     */
    private String activityCode;
    /**
     * 活动版本号
     */
    private Integer activityVersion;
    /**
     * 静态内容类型
     * */
    private String staticContentType;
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
