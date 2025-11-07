package com.qunar.marketing.resource.platform.engine.service.action;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.engine.service.action.sort.SortHandleStrategy;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.MATERIAL_NAME;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @Author zichengc.li
 * @Date 2024/12/25 20:12
 * @Description 排序行为处理
 */
@Slf4j
@Service("sortAction")
public class SortActionStrategy extends AbstractActionStrategy {

    @Resource
    private Map<String, SortHandleStrategy> sortHandleStrategyMap;


    @Override
    public ActionResult doExecute(ActionContext ruleContext) throws Exception {
        // 反序列化素材配置
        List<JSONObject> contentList = JsonUtils.fromJson(ruleContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        Set<String> sortElements = contentList.stream().map(x -> x.getString(MATERIAL_NAME)).collect(Collectors.toSet());

        // 获取排序策略名
        String sortStrategy = CommonUtils.getConfigParam(ruleContext, ActionConstant.STRATEGY);
        if (StringUtils.isBlank(sortStrategy)) {
            return failResult(FailReasonEnum.ACTION_EMPTY);
        }

        // 遍历排序策略，进行素材排序
        for (String strategyName : SPLITTER_COMMA.splitToList(sortStrategy.trim())) {
            SortHandleStrategy sortHandleStrategy = sortHandleStrategyMap.get(strategyName);
            ActionResult actionResult = sortHandleStrategy.sort(contentList, sortElements, ruleContext);
            if (Objects.isNull(actionResult) || !actionResult.isActionResult()) {
                return buildResult(actionResult);
            }
        }

        ruleContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(contentList));
        return successResult();
    }


}
