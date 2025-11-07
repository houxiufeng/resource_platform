package com.qunar.marketing.resource.platform.position.service.ingest;

import com.alibaba.fastjson.JSONObject;
import com.qunar.marketing.resource.platform.api.invoker.CreditGrantDqInvoker;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.util.CommonUtils.dayBetween;

@Service
@Slf4j
public class CreditGrantDefaultIngestor implements Ingestor<JSONObject, CreditGrantDqInvoker.QueryCreditNoteResponse>{

    @Override
    public JSONObject ingestData(CreditGrantDqInvoker.QueryCreditNoteResponse queryCreditNoteResponse, JSONObject jsonContent) {
        CreditGrantDqInvoker.PerformanceNoteVO performanceNote = Optional.ofNullable(queryCreditNoteResponse.getPerformanceNoteList()).map(x -> x.get(0)).orElse(null);
        if (performanceNote == null) {
            return null;
        }
        String money = performanceNote.getCreditLimitShow();
        Integer days = Optional.ofNullable(dayBetween(new Date(), performanceNote.getDueDate())).orElse(-1);
        String jumpUrl = Optional.ofNullable(performanceNote.getDescVO()).map(x -> x.getJumpUrl()).orElse(null);
        if (StringUtils.isAnyBlank(money, jumpUrl) || days < 0) {
            return null;
        }

        jsonContent.put("jumpUrl", jumpUrl);
        jsonContent.put("day", days);
        jsonContent.put("money", money);
        return jsonContent;
    }

}
