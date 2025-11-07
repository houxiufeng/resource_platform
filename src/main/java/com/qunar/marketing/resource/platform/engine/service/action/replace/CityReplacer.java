package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service("CityReplacer")
public class CityReplacer extends AbstractReplacer {

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;

    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        String userName = null;
        try {
            ActionContext actionContext = replaceRequest.getActionContext();
            userName = actionContext.getReqContext().getUserName();
            UserIntentionResponse.UserIntention userIntentionInfo = userIntentionDqInvoker.getUserIntention(replaceRequest.getActionContext().getReqContext(), null);
            // 意图城市为空，则取用户当前定位城市
            String intentionCity = Objects.nonNull(userIntentionInfo) && StringUtils.isNotEmpty(userIntentionInfo.getIntentionCity())
                    ? userIntentionInfo.getIntentionCity()
                    : Optional.ofNullable(actionContext.getReqContext().getBParam()).map(s -> JsonUtils.fromJson(s, BParam.class)).map(BParam::getJumpCity).orElse(null);
            // 判空拦截
            log.info("CityReplacer intentionCity={}, userName={}", intentionCity, userName);
            if (StringUtils.isNotEmpty(intentionCity)) {
                fieldResultMap.put(FieldConstant.CITY, intentionCity);
            }

            if (Objects.nonNull(userIntentionInfo)) {
                //意图城市的出发地和目的地都在的话,并且长度为2，透传给前端
                boolean intentionLengthTwo = StringUtils.isNotBlank(userIntentionInfo.getIntentionCity()) && userIntentionInfo.getIntentionCity().length() == 2;
                boolean fromCityLengthTwo = StringUtils.isNotBlank(userIntentionInfo.getFromCity()) && userIntentionInfo.getFromCity().length() == 2;
                if (intentionLengthTwo && fromCityLengthTwo) {
                    fieldResultMap.put(FieldConstant.LEFT_CITY, userIntentionInfo.getFromCity());
                    fieldResultMap.put(FieldConstant.RIGHT_CITY, userIntentionInfo.getIntentionCity());
                }
            }

        } catch (Exception e) {
            log.error("CityReplacer_error, userName={}", userName, e);
            QMonitor.recordOne("CityReplacer_error");
        }
        return fieldResultMap;
    }

}
