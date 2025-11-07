package com.qunar.marketing.resource.platform.engine.service.action.extractor;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CreditGrantDqInvoker;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.util.CommonUtils.dayBetween;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 15:40
 * @Description
 */
@Service("hotelTaskPopExtractorStrategy")
public class HotelTaskPopExtractorStrategy implements ExtractorHandleStrategy<CreditGrantDqInvoker.QueryCreditNoteResponse> {


    @Override
    public ActionResult handle(ActionContext actionContext, CreditGrantDqInvoker.QueryCreditNoteResponse queryCreditNoteResponse) {
        List<JSONObject> materials = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));

        if (CollectionUtils.isNotEmpty(materials)) {
            materials.forEach(m -> ingestData(m, queryCreditNoteResponse));
        }

        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(materials));
        return ActionResult.success();
    }


    private void ingestData(JSONObject jsonContent, CreditGrantDqInvoker.QueryCreditNoteResponse queryCreditNoteResponse) {
        CreditGrantDqInvoker.PerformanceNoteVO performanceNote = Optional.ofNullable(queryCreditNoteResponse.getPerformanceNoteList()).map(x -> x.get(0)).orElse(null);
        if (performanceNote == null) {
            return;
        }

        String money = performanceNote.getCreditLimitShow();
        Integer days = Optional.ofNullable(dayBetween(new Date(), performanceNote.getDueDate())).orElse(-1);
        String jumpUrl = Optional.ofNullable(performanceNote.getDescVO()).map(x -> x.getJumpUrl()).orElse(null);
        if (StringUtils.isAnyBlank(money, jumpUrl) || days < 0) {
            return;
        }

        jsonContent.put("jumpUrl", jumpUrl);
        jsonContent.put("day", days);
        jsonContent.put("money", money);
    }


}
