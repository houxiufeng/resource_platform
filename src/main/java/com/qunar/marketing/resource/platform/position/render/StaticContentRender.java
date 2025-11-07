package com.qunar.marketing.resource.platform.position.render;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.model.Schema;
import java.util.List;

/**
 * 针对mng的配置，check配置的内容是否OK
 * 实时投放时，分别进行数据或者活动的渲染
 */
public interface StaticContentRender<T> {

    String checkMngContentConfig(String displayType, Schema schema, JSONArray jr);

    String getTypeCode();

    List<JSONObject> buildDatas(String staticConfigContent);
    JSONObject buildData(String staticConfigContent);

}
