package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.model.dto.TrainNewUserWelfareDto;

import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

import lombok.extern.slf4j.Slf4j;
import qunar.tc.qconfig.client.spring.QMapConfig;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.USER_NAME;

/**
 * @author leileil.zhang
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class TrainNewUserWelfareDqInvoker extends BaseDataQueryInvoker<TrainNewUserWelfareDto, Map<String, String>> {

    private static final String USERNAME = "username";

    public static final String USER_ID = "userId";

    public static final String ACTIVITY_CODE = "activityCode";

    @QMapConfig(value = "invoker.properties", key = "trainNewUserWelfareActivityCode", defaultValue = "250605trainnewquanyi")
    private static volatile String activityCode;


    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public TrainNewUserWelfareDto parseResult(Map<String, String> params, String response) throws Exception {
        TrainNewUserWelfareDto apiResult = JsonUtils.fromJson(response, TrainNewUserWelfareDto.class);
        if (Objects.isNull(apiResult) || Objects.isNull(apiResult.getResponseBizHead()) || !Boolean.TRUE.equals(apiResult.getResponseBizHead().getSuccuss())) {
            QMonitor.recordOne("trainNewUserWelfareDqInvoker_response_parse_fail");
            return null;
        }
        log.info("trainNewUserWelfareDqInvokeParseSuccess, param:{}, result:{}", JsonUtils.toJson(params), JsonUtils.toJson(apiResult));
        return apiResult;
    }


    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("trainNewUserWelfare_%s_%s", params.get(USER_NAME), params.get(USER_ID));
    }

    public TrainNewUserWelfareDto queryWelfare(String userName, String uid) {
        Map<String, String> paramMap = Maps.newHashMap();
        paramMap.put(USERNAME, userName);
        paramMap.put(USER_ID, uid);
        paramMap.put(ACTIVITY_CODE, activityCode);
        return query(paramMap);
    }

}
