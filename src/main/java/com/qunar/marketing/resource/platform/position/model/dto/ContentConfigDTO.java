package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author zichengc.li
 * @Date 2024/1/19 11:40
 * @Description
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContentConfigDTO extends ContentCommonConfigVo {

    /**
     * 主标题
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
     * 副标题
     */
    private String subTitle;
    /**
     * 跳转url
     */
    private String jumpUrl;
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
    String imageColor;
    /**
     * 意向城市
     */
    private String intentionCity;
    /**
     * icon图片地址
     */
    private String bannerIconUrl;

    /**
     * icon图片宽度
     */
    private Integer bannerIconWidth;

    /**
     * icon图片高度
     */
    private Integer bannerIconHeight;

    /**
     * 营销条背景颜色
     */
    private String bannerBackgroundColor;

    /**
     * 标题字体颜色
     */
    private String bannerTitleColor;

    /**
     * 标题文案
     */
    private String bannerTitle;
    /**
     * appBanner跳转url
     */
    private String appBannerJumpUrl;
    /**
     * 文案
     */
    private String copyWriting;
    /**
     * 文案2
     */
    private String copyWritingTwo;
    /**
     * 图片url2
     */
    private String imageUrlTwo;
    /**
     * 城市，新版腰卡使用
     */
    private String city;
    /**
     * 左城市，一般指出发地城市
     */
    private String leftCity;
    /**
     * 右城市，一般指目的地城市
     */
    private String rightCity;

}
