package com.qunar.marketing.resource.platform.engine.service.action.sort;

import com.alibaba.fastjson.JSONObject;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;

import java.util.List;
import java.util.Set;

/**
 * @Author zichengc.li
 * @Date 2024/12/25 20:18
 * @Description
 */
public interface SortHandleStrategy {


    /**
     * 素材排序
     *
     * @param contentList  原始的素材列表
     * @param sortElements 需要参与排序的元素名
     * @param ruleContext  请求上下文
     */
    ActionResult sort(List<JSONObject> contentList, Set<String> sortElements, ActionContext ruleContext);


}
