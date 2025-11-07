package com.qunar.marketing.resource.platform.position.engine.vo.yaoka;

import lombok.Data;
import lombok.ToString;

import java.util.List;

@Data
@ToString(callSuper = true)
public class LowPriceImgCardVO extends BaseImgVO {
    private String topTitleUrl;
    /**
     * 遮罩图
     */
    private String topShadowUrl;
    private String subTitle;
    private String city;
    /**
     * 遮罩渐变色
     */
    List<String> topShadowColors;
    /**
     * 客户端时间戳
     */
    private String timeStamp;

    public LowPriceImgCardVO() {
    }

    public LowPriceImgCardVO(String imgUrl, String jumpUrl, String topTitleUrl, String topShadowUrl, String subTitle, List<String> topShadowColors) {
        super(imgUrl, jumpUrl);
        this.topTitleUrl = topTitleUrl;
        this.topShadowUrl = topShadowUrl;
        this.subTitle = subTitle;
        this.topShadowColors = topShadowColors;
    }
}
