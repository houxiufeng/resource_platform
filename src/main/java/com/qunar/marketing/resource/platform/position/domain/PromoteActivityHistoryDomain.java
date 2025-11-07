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
@Table(name = "tb_promote_activity_history")
public class PromoteActivityHistoryDomain {
    /**
     * 主键
     */
    @Id
    @GeneratedValue(generator = "JDBC")
    private Long id;
    /**
     * 活动名称
     */
    private String name;
    /**
     * 活动编码
     */
    private String code;
    /**
     * 所属资源位编码
     */
    private String resourceCode;
    /**
     * 活动状态 ActivityStatusEnum
     */
    private String status;
    /**
     * 优先级 越小越靠前
     */
    private Integer priority;
    /**
     * 版本号
     */
    private Integer version;

    /**
     * 白名单
     * */
    private String whiteList;
    /**
     * 白名单配置 List<ActivityConfigDetailVo>
     * */
    private String whiteListConfig;
    /**
     * 灰度比列
     */
    private Integer grayRate;
    /**
     * 开始时间
     */
    private Date startTime;
    /**
     * 结束时间
     */
    private Date endTime;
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
     * 最后一次编辑人
     */
    private String lastModifier;

    /**
     * 流水ID
     */
    private String processId;
    /**
     * 责任人
     * */
    private String responsiblePerson;


    /**
     * 之前的版本，例如升级等
     * */
    private Integer preVersion;


    /**
     * 1 自动化创建 0 手动创建
     * */
    private Integer automatic;

}
