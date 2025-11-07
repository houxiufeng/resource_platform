package com.qunar.marketing.resource.platform.engine.service.action.extractor;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.RealNameVo;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 15:53
 * @Description
 */
@Slf4j
@Service("realNamePopExtractorStrategy")
public class RealNamePopExtractorStrategy implements ExtractorHandleStrategy<RealNameVo> {


    @Override
    public ActionResult handle(ActionContext actionContext, RealNameVo realNameVo) {
        String userId = actionContext.getReqContext().getUserId();
        String userName = actionContext.getReqContext().getUserName();

        boolean pass = Optional.ofNullable(realNameVo).map(RealNameVo::getRealAuthRank).map(rank -> rank < 2).orElse(false);
        if (!pass) {
            log.info("realNamePopStrategy_not_pass, userName={}, userId={}", userName, userId);
            return ActionResult.fail(FailReasonEnum.CHECK_NO_PASS);
        }

        List<JSONObject> materialList = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        if (CollectionUtils.isNotEmpty(materialList)) {
            materialList.forEach(m -> buildPopInfo(m, actionContext.getStrategyConfig().getActivityCode()));
        }
        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(materialList));

        return ActionResult.success();
    }


    private void buildPopInfo(JSONObject jsonContent, String activityCode) {
        jsonContent.put("popType", 1);
        jsonContent.put("activityId", "verification");
        jsonContent.put("businessType", "finance");
        jsonContent.put("resourceActivityCode", activityCode);
    }

}
