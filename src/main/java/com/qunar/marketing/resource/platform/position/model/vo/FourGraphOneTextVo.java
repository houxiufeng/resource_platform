package com.qunar.marketing.resource.platform.position.model.vo;

import lombok.Data;

import java.util.Map;

/**
 * 四图一文vo
 * @author xiaokai.lin
 * @date 2023/11/27 17:19
 */
@Data
public class FourGraphOneTextVo extends  ContentCommonConfigVo {

    /**
     * 主标题url
     */
    private String mainTitleUrl;

    /**
     * 动态主标题url
     */
    private String dynamicMainTitleUrl;

    /**
     * 图片url
     */
    private String imageUrl;

    /**
     * 副标题文案
     */
    private String subTitle;

    /**
     * 顶部标题url
     */
    private String topTitleUrl;

    /**
     * 遮盖图url
     */
    private String hideUrl;

    /**
     * 遮罩渐变色（色值）
     */
    private String imageColor;

    /**
     * 意向城市
     */
    private String intentionCity;

    /**
     * 腰卡专用
     * */
    private Map<String,String> abTest;
}
