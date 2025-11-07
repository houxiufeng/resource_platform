package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

/**
 * banner广告接口返回值
 * @author xiaokai.lin
 * @date 2024/6/13 20:37
 */
@Data
public class AdvertBannerResp {

    /**
     * 底图
     */
    private String imageURL;

    /**
     * 跳转
     */
    private String clickURL;

    /**
     * 监控链接
     */
    private String monitorUrl;
}
