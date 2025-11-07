package com.qunar.marketing.resource.platform.position.engine.vo.yaoka;

import lombok.Data;

/**
 * 标准图片返回类
 *
 * @Author: zhongshibo
 * @Date: 2023/10/11 17:24
 */
@Data
public class BaseImgVO {

    private String title;
    private String imgUrl;
    private String jumpUrl;

    public BaseImgVO() {
    }

    public BaseImgVO(String imgUrl, String jumpUrl) {
        this.imgUrl = imgUrl;
        this.jumpUrl = jumpUrl;
    }
}
