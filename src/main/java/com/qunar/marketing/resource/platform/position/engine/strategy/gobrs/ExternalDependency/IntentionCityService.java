package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class IntentionCityService implements ExternalDependencyService {

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        UserIntentionResponse.UserIntention userIntentionInfo = userIntentionDqInvoker.getUserIntention(strategyContext.getUserRequestContext(), null);
        // 意图城市为空，则取用户当前定位城市
        String intentionCity = Objects.nonNull(userIntentionInfo) && StringUtils.isNotEmpty(userIntentionInfo.getIntentionCity())
                ? userIntentionInfo.getIntentionCity()
                : Optional.ofNullable(strategyContext.getUserRequestContext().getBParam()).map(s -> JsonUtils.fromJson(s, BParam.class)).map(BParam::getJumpCity).orElse(null);
        // 判空拦截
        if (StringUtils.isEmpty(intentionCity)) {
            log.info("IntentionCityService_city_empty, activityCode={}, uid={}", strategyContext.getConfigInfo().getPromoteActivityHistoryDomain().getCode(), strategyContext.getUserRequestContext().getUid());
            return true;
        }
        PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain();
        String contentConfig = promoteActivityStrategyHistoryDomain.getContentConfig();
        List<JSONObject> jsonList = JsonUtils.fromJson(contentConfig, JsonUtils.buildCollectionType(List.class, JSONObject.class));
        for (JSONObject jsonObject : jsonList) {
            jsonObject.put("city", intentionCity);
        }
        promoteActivityStrategyHistoryDomain.setContentConfig(JsonUtils.toJson(jsonList));
        return true;
    }

}
