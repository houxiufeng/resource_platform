package com.qunar.marketing.resource.platform.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * c参
 *
 * @author xiaokai.lin
 * @date 2023/10/24 11:36
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Cparam {

    private String gid;

    private String uid;

    private String vid;

    private String pid;

    private String cid;

    private String sid;

    private String t;

    private String usid;

    private String un;

    private String model;

    private String ke;

    private String cqp;

    /**
     * 经度
     */
    private String lgt;

    /**
     * 维度
     */
    private String lat;
    /**
     * plat=hos 代表鸿蒙
     */
    private String plat;

}
