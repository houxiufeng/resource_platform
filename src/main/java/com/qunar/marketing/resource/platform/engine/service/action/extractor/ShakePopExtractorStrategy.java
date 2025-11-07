package com.qunar.marketing.resource.platform.engine.service.action.extractor;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.ShakePopupVo;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 16:06
 * @Description
 */
@Slf4j
@Service("shakePopExtractorStrategy")
public class ShakePopExtractorStrategy implements ExtractorHandleStrategy<ShakePopupVo> {

    private static final String XHS = "xhs";

    private static final String XHSYAOYIYAO = "xhsYaoyiyao";


    @Override
    public ActionResult handle(ActionContext actionContext, ShakePopupVo shakePopupVo) {
        List<JSONObject> materialList = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        if (CollectionUtils.isNotEmpty(materialList)) {
            materialList.forEach(m -> buildPopInfo(m, shakePopupVo, actionContext.getStrategyConfig().getActivityCode()));
        }
        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(materialList));
        return ActionResult.success();
    }


    public void buildPopInfo(JSONObject jsonContent, ShakePopupVo data, String activityCode) {
        jsonContent.put("popType", 15);
        jsonContent.put("jumpUrl", data.getJumpUrl());
        jsonContent.put("lottieZip", data.getLottieZip());
        jsonContent.put("lottieWidth", data.getWidth());
        jsonContent.put("lottieHeight", data.getHeight());
        jsonContent.put("waitTimeMill", data.getWaitTimeMill());
        jsonContent.put("timeoutMill", data.getTimeoutMill());
        jsonContent.put("activityId", XHSYAOYIYAO);
        jsonContent.put("businessType", XHS);
        jsonContent.put("resourceActivityCode", activityCode);
    }


}
