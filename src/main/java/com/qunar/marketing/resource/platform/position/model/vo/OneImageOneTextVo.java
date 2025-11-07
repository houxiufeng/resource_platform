package com.qunar.marketing.resource.platform.position.model.vo;

import lombok.Data;

/**
 * 一图一文vo
 * @author xiaokai.lin
 * @date 2024/2/27 16:52
 */
@Data
public class OneImageOneTextVo extends ContentCommonConfigVo {

    /**
     * 图片
     */
    private String imageUrl;

    /**
     * 文案
     */
    private String copyWriting;

}
