package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.mobile.api.classify.ApolloUserGroupService;
import com.qunar.flight.mobile.vo.classify.ApolloGroupValueEnum;
import com.qunar.flight.mobile.vo.classify.ApolloGroupValueVO;
import com.qunar.flight.mobile.vo.classify.ApolloUserGroupRequestVO;
import com.qunar.flight.mobile.vo.classify.ApolloUserGroupResultVO;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.config.RemoteServiceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ServiceTypeEnum;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.logging.log4j.util.Strings;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * 阿波罗分组调用
 * @author xiaokai.lin
 * @date 2024/7/18 19:57
 * @desc <a href="https://wiki.corp.qunar.com/pages/viewpage.action?pageId=934534850">...</a>
 */
@Slf4j
@Service
public class ApolloGroupService implements ExternalDependencyService {

    @DubboReference(version = "1.0.0", registry = "apolloUserGroup", id = "apolloUserGroupService", check = false, timeout = 500, cluster = "failfast")
    private ApolloUserGroupService apolloUserGroupService;

    private final static String GROUP_NAMES = "groupNames";

    private final static String CONDITION = "condition";

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        // 获取用户信息
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        String userName = userRequestContext.getUserName();
        if (StringUtils.isBlank(userName)) {
            QMonitor.recordOne("apollo_group_check_un_blank");
            return false;
        }
        // 取资源位信息
        PromoteActivityStrategyHistoryDomain activityStrategy = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain();
        String resourceCode = strategyContext.getConfigInfo().getPromoteActivityHistoryDomain().getResourceCode();
        String activityCode = activityStrategy.getActivityCode();
        // 获取配置信息
        RemoteServiceInfo remoteServiceInfo = RemoteServiceConfig.findRemoteServiceInfo(resourceCode, activityCode, this.getClass().getSimpleName());
        if (remoteServiceInfo == null) {
            log.error("apollo_group_check_config_null, actCode:{}", activityCode);
            QMonitor.recordOne("apollo_group_check_config_null");
            return false;
        }
        // 解析配置参数
        String groupNamesStr = Optional.ofNullable(remoteServiceInfo.getParams()).map(x -> x.getString(GROUP_NAMES)).orElse(Strings.EMPTY);
        String condition = Optional.ofNullable(remoteServiceInfo.getParams()).map(x -> x.getString(CONDITION)).orElse(Strings.EMPTY);
        List<String> groupNames = SPLITTER_COMMA.splitToList(groupNamesStr);
        if (StringUtils.isBlank(condition) || CollectionUtils.isEmpty(groupNames)) {
            log.error("apollo_group_check_config_parse_error, actCode:{}", activityCode);
            QMonitor.recordOne("apollo_group_check_config_parse_error");
            return false;
        }
        // 请求分组接口
        Map<String, ApolloGroupValueVO> groupNameAndValueMap = getApolloGroupResult(userName, groupNames);
        if (MapUtils.isEmpty(groupNameAndValueMap)) {
            log.error("apollo_group_check_resp_null, actCode:{}", activityCode);
            QMonitor.recordOne("apollo_group_check_resp_null");
            return false;
        }
        HashMap<String, Object> param = Maps.newHashMap();
        groupNameAndValueMap.forEach((k, v) -> param.put(k, v.getGroupValue() != null && ApolloGroupValueEnum.Y.equals(v.getGroupValue())));
        return CommonUtils.matchCondition(condition, param);
    }


    /**
     * 获取apollo分组结果
     * @param userName   用户名
     * @param groupNames apollo分组列表
     * @return           apollo分组结果
     */
    private Map<String, ApolloGroupValueVO> getApolloGroupResult(String userName, List<String> groupNames) {
        long start = System.currentTimeMillis();
        try {
            // 构建参数
            ApolloUserGroupRequestVO apolloUserGroupRequestVO = new ApolloUserGroupRequestVO();
            apolloUserGroupRequestVO.setGroupNameList(Lists.newArrayList(groupNames));
            apolloUserGroupRequestVO.setUserName(userName);
            // 请求接口
            ApolloUserGroupResultVO userGroupResult = apolloUserGroupService.getUserGroupResult(apolloUserGroupRequestVO);
            log.info("get_apollo_group_result, result:{}", JsonUtils.toJson(userGroupResult));
            // 返回为空
            if (userGroupResult == null || !userGroupResult.isSuccess()) {
                log.error("get_apollo_group_result_null, un:{}", userName);
                QMonitor.recordOne("get_apollo_group_result_null");
                return null;
            }
            return userGroupResult.getGroupNameAndValueMap();
        } catch (Exception e) {
            log.error("get_apollo_group_result_error, un:{}, groupNames:{}", userName, JsonUtils.toJson(groupNames), e);
            QMonitor.recordOne("get_apollo_group_result_error");
        } finally {
            QMonitor.recordQuantile("get_apollo_group_result_total", System.currentTimeMillis() - start);
        }
        return null;
    }
}
