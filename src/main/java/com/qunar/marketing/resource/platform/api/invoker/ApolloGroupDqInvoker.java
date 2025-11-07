package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.ApolloGroupResp;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.api.invoker.IdentityDqInvoker.USER_NAME;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.APP_CODE;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.YES;
import static com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ApolloGroupStrategy.GROUP_NAME;

/**
 * Apollo分组接口
 * @author xiaokai.lin
 * @date 2025/1/2 11:43
 * @desc <a href="https://wiki.corp.qunar.com/pages/viewpage.action?pageId=1053703387">...</a>
 */
@Slf4j
@Service
@DependsOn("invokerConfig")
public class ApolloGroupDqInvoker extends BaseDataQueryInvoker<Boolean, Map<String, String>> {

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        HashMap<String, Object> reqParams = Maps.newHashMap();
        reqParams.put("groupNameList", List.of(params.get(GROUP_NAME)));
        reqParams.put("userName", params.get(USER_NAME));
        reqParams.put("source", APP_CODE);
        return JsonUtils.toJson(reqParams);
    }

    @Override
    public Boolean parseResult(Map<String, String> params, String response) throws Exception {
        String userName = params.get(USER_NAME);
        String groupName = params.get(GROUP_NAME);

        ApolloGroupResp apolloGroupResp = JsonUtils.fromJson(response, ApolloGroupResp.class);
        if (apolloGroupResp == null || !apolloGroupResp.isSuccess()) {
            log.info("apollo_group_invoker_resp_error, groupName={}, un={}", groupName, userName);
            QMonitor.recordOne("apollo_group_invoker_resp_error");
            return Boolean.FALSE;
        }
        Map<String, ApolloGroupResp.GroupValue> groupMap = apolloGroupResp.getGroupNameAndValueMap();
        if (MapUtils.isEmpty(groupMap) || groupMap.get(groupName) == null) {
            log.info("apollo_group_invoker_value_error, groupName={}, un={}", groupName, userName);
            QMonitor.recordOne("apollo_group_invoker_value_error");
            return Boolean.FALSE;
        }
        ApolloGroupResp.GroupValue groupValue = groupMap.get(groupName);
        return YES.equals(groupValue.getGroupValue());
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("agi_%s_%s", params.get(GROUP_NAME), params.get(USER_NAME));
    }

    public Boolean hitApolloGroup(String userName, String groupName) {
        if (StringUtils.isBlank(userName) || StringUtils.isBlank(groupName)) {
            return Boolean.FALSE;
        }
        HashMap<String, String> params = Maps.newHashMap();
        params.put(GROUP_NAME, groupName);
        params.put(USER_NAME, userName);
        return query(params);
    }
}
