package com.qunar.marketing.resource.platform.position.service.replace.biz;

import com.qunar.marketing.resource.platform.position.model.dto.ReplaceFiledDto;

/**
 * @author yunhe.wei
 */
public interface ReplaceFieldService {
    /**
     * 是否支持
     */
    boolean support(String biz);

    /**
     * 替换跳转链接
     */
    String replaceJumpUrl(ReplaceFiledDto replaceFiledDto);

    /**
     * 替换顶部标题图片
     */
    String replaceTopTitleUrlUrl(ReplaceFiledDto replaceFiledDto);
}
