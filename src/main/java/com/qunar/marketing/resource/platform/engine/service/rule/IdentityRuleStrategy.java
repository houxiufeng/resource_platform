package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.api.CompletableFutureTemplate;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.IdentityEnum;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.config.IdentityStrategyConfig;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.service.identity.BaseIdentityService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.*;

/**
 * @Author zichengc.li
 * @Date 2024/12/12 16:20
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.IDENTIFY_RULE)
@StrategyInfo(name = "身份策略", code = RuleConstant.IDENTIFY_RULE, desc = "身份查询过滤")
public class IdentityRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private ExecutorService identityExecutor;

    @QMapConfig(value = "position.properties", key = "identity_strategy_async_time", defaultValue = "250")
    private static volatile long asyncTime;

    public static final List<String> ORDINARY_USER_LIST = List.of(IdentityEnum.ORDINARY_USER.name());


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws ExecutionException {
        // 获取策略参数
        String identities = CommonUtils.getConfigParam(ruleConfig, RuleConstant.IDENTITIES);
        if (StringUtils.isBlank(identities)) {
            return failResult(FailReasonEnum.PARAM_MISSING);
        }
        List<String> inputIdentities = SPLITTER_COMMA.splitToList(identities).stream()
                .map(item -> IdentityStrategyConfig.identityEnumMap.get(item)).collect(Collectors.toList());

        // 只验所有用户，无需调用接口
        if (inputIdentities.size() == NUM_ONE && IdentityEnum.ORDINARY_USER.name().equals(inputIdentities.get(0))) {
            ruleContext.getResourceContext().setIdentityEnumList(inputIdentities);
            return successResult();
        }

        // 根据配置文件，身份进行分类
        Map<BaseIdentityService, List<String>> strategies = inputIdentities.stream().collect(Collectors.groupingBy(item -> {
            IdentityStrategyConfig.IdentityConfigItem identityConfigItem = IdentityStrategyConfig.identityConfigMap.get(item);
            return identityConfigItem.getIdentityService();
        }));

        // 异步请求接口，并且聚合结果
        List<CompletableFuture<List<String>>> futures = strategies.entrySet().stream().map(item -> CompletableFutureTemplate.orTimeout(CompletableFuture.supplyAsync(() ->
                item.getKey().checkIdentity(ruleContext, item.getValue()), identityExecutor), Duration.ofMillis(asyncTime)).exceptionally(throwable -> {
            log.error("identity_strategy_check_error, un:{}, identity:{}", ruleContext.getReqContext().getUserName(), JsonUtils.toJson(item.getValue()));
            QMonitor.recordOne("identity_strategy_check_error");
            return Collections.emptyList();
        })).collect(Collectors.toList());
        List<String> hitIdentities = futures.stream().map(CompletableFuture::join).flatMap(List::stream).collect(Collectors.toList());

        // 所有用户兜底，构建返回结果
        hitIdentities = CollectionUtils.isEmpty(hitIdentities) ? ORDINARY_USER_LIST : hitIdentities;
        ruleContext.getResourceContext().setIdentityEnumList(hitIdentities);
        inputIdentities.retainAll(hitIdentities);

        String configOperator = CommonUtils.getConfigOperator(ruleConfig, RuleConstant.IDENTITIES);
        if (configOperator == null) {
            return failResult(FailReasonEnum.IDENTITY_MISSED, "身份表达式配置错误");
        }


        if (IN_OPERATOR.equals(configOperator)) {
            if (CollectionUtils.isEmpty(inputIdentities)) {
                return failResult(FailReasonEnum.IDENTITY_MISSED, "配置身份：" + identities + "，命中身份：" + JsonUtils.toJson(hitIdentities));
            }
            return successResult();
        }

        if (NOT_IN_OPERATOR.equals(configOperator)) {
            if (CollectionUtils.isEmpty(inputIdentities)) {
                return successResult();
            }
            return failResult(FailReasonEnum.IDENTITY_MISSED, "配置身份：" + identities + "，命中身份：" + JsonUtils.toJson(hitIdentities));
        }

        return failResult(FailReasonEnum.IDENTITY_MISSED, "配置身份：" + identities + "，命中身份：" + JsonUtils.toJson(hitIdentities));
    }


}

