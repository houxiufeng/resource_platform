package com.qunar.marketing.resource.platform.position.model.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 资源位信息
 */
@Data
@Builder
public class PageVo<T> {

    private Long totalNum;

    private List<T> list;

    public PageVo(Long totalNum, List<T> list) {
        this.totalNum = totalNum;
        this.list = list;
    }
}
