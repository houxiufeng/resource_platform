package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

/**
 * 内容卡片接口参数
 * @author xiaokai.lin
 * @date 2023/10/18 14:45
 */
@Data
public class ContentCardParam {

    /**
     * 城市
     */
    private String jumpCity;

    /**
     * 图片宽度
     */
    private String imgWidth;

    /**
     * 图片高度
     */
    private String imgHeight;

    /**
     * 榜单标题  如：温泉酒店
     */
    private String rankListName;

    /**
     * 0趣玩榜对应ticket    1趣住榜对应hotel
     */
    private String rankType;

    /**
     * AB分桶信息
     */
    private String abTestBucket;
}
