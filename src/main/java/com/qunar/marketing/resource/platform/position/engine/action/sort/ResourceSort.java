package com.qunar.marketing.resource.platform.position.engine.action.sort;

import com.alibaba.fastjson.JSONObject;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;

import java.util.List;
import java.util.Set;

public interface ResourceSort {
    /**
     *
     * @param contentList   原始的素材列表
     * @param sortElements  需要参与排序的元素名
     */
    void sort(List<JSONObject> contentList, Set<String> sortElements, PositionStrategyContext.SortInfo sortInfo);

    /**
     * 准备排序所需的数据
     * @param strategyContext
     */
    default void prepareData(PositionStrategyContext strategyContext) {}
}
