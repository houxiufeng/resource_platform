package com.qunar.marketing.resource.platform.position.service.ingest;

import com.alibaba.fastjson.JSONObject;
import com.qunar.marketing.resource.platform.api.invoker.CreditGrantDqInvoker;
import com.qunar.marketing.resource.platform.position.enums.BusinessTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.util.CommonUtils.dayBetween;
import static org.apache.commons.lang3.StringUtils.isAnyBlank;

@Service
@Slf4j
public class SaveMoneyTaskIngestor implements Ingestor<JSONObject, CreditGrantDqInvoker.QueryCreditNoteResponse>{

    @Override
    public JSONObject ingestData(CreditGrantDqInvoker.QueryCreditNoteResponse queryCreditNoteResponse, JSONObject jsonContent) {
        String businessLine = queryCreditNoteResponse.getBusinessLine();
        CreditGrantDqInvoker.PerformanceNoteVO performanceNote = Optional.ofNullable(queryCreditNoteResponse.getPerformanceNoteList()).map(x -> x.get(0)).orElse(null);
        if (performanceNote == null) {
            return null;
        }
        String money = performanceNote.getCreditLimitShow();
        Integer days = Optional.ofNullable(dayBetween(new Date(), performanceNote.getDueDate())).orElse(-1);
        CreditGrantDqInvoker.CreditProductDescVO descVO = performanceNote.getDescVO();
        if (descVO == null) {
            return null;
        }
        boolean anyBlank = isAnyBlank(money, businessLine, descVO.getJumpUrl());
        if (anyBlank || days < 0) {
            return null;
        }
        JSONObject result = new JSONObject();
        result.put("name", jsonContent.getString("taskName"));
        result.put("special", jsonContent);
        jsonContent.put("hotelFlowOrderBannerMoney", money);
        jsonContent.put("hotelFlowOrderBannerDay", days+"");
        jsonContent.put("hotelFlowOrderBannerBusinessName", BusinessTypeEnum.getDesc(businessLine));
        jsonContent.put("hotelFlowOrderBannerJumpUrl", "qunarphone://" + descVO.getJumpUrl());
        //hotelFlowOrderBannerSubtitle 这个属性从页面模型直接设置
        return result;
    }

}
