package com.qunar.marketing.resource.platform.engine.service.action.extractor;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2025/4/23 18:31
 * @Description
 */
@Service("apolloActivityExtractorStrategy")
public class ApolloActivityExtractorStrategy implements ExtractorHandleStrategy<JSONObject> {


    @Override
    public ActionResult handle(ActionContext actionContext, JSONObject jsonObject) {
        if (Objects.isNull(jsonObject) || jsonObject.isEmpty()) {
            return ActionResult.fail(FailReasonEnum.RESULT_EMPTY);
        }

        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(Lists.newArrayList(jsonObject)));
        return ActionResult.success();
    }

}
