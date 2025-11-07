package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.api.CompletableFutureTemplate;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.IdentityEnum;
import com.qunar.marketing.resource.platform.position.config.IdentityStrategyConfig;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.service.identity.BaseIdentityService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.NUM_ONE;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

@Task(value = "identify")
@Slf4j
@StrategyInfo(name = "身份", code = "identify", desc = "身份控制")
public class IdentityStrategy extends AbstractPositionStrategy {

    @Resource
    private ExecutorService identityExecutor;

    @QMapConfig(value = "position.properties", key = "identity_strategy_async_time", defaultValue = "250")
    private static volatile long asyncTime;

    public static final List<String> ORDINARY_USER_LIST = List.of(IdentityEnum.ORDINARY_USER.name());

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        // 获取策略参数
        String userName = strategyParam.getUserRequestContext().getUserName();
        Map<Object, StrategyInstanceConfig> taskConfig = strategyParam.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        List<String> inputIdentities = SPLITTER_COMMA.splitToList(conditionConfig.getValue1()).stream()
                .map(item -> IdentityStrategyConfig.identityEnumMap.get(item)).collect(Collectors.toList());

        // 只验所有用户，无需调用接口
        if (inputIdentities.size() == NUM_ONE && IdentityEnum.ORDINARY_USER.name().equals(inputIdentities.get(0))) {
            strategyParam.getResultInfo().setIdentityEnums(inputIdentities);
            return createSuccessResult(strategyParam, "配置项为所有用户ordinaryUser");
        }

        // 根据配置文件，身份进行分类
        Map<BaseIdentityService, List<String>> strategies = inputIdentities.stream().collect(Collectors.groupingBy(item -> {
            IdentityStrategyConfig.IdentityConfigItem identityConfigItem = IdentityStrategyConfig.identityConfigMap.get(item);
            return identityConfigItem.getIdentityService();
        }));

        // 异步请求接口，并且聚合结果
        List<CompletableFuture<List<String>>> futures = strategies.entrySet().stream().map(item -> CompletableFutureTemplate.orTimeout(CompletableFuture.supplyAsync(() ->
                item.getKey().checkIdentity(strategyParam, item.getValue()), identityExecutor), Duration.ofMillis(asyncTime)).exceptionally(throwable -> {
                    log.error("identity_strategy_check_error, un:{}, identity:{}", userName, JsonUtils.toJson(item.getValue()));
                    QMonitor.recordOne("identity_strategy_check_error");
                    return Collections.emptyList();
                })).collect(Collectors.toList());
        List<String> hitIdentities = futures.stream().map(CompletableFuture::join).flatMap(List::stream).collect(Collectors.toList());

        // 所有用户兜底，构建返回结果
        hitIdentities = CollectionUtils.isEmpty(hitIdentities) ? ORDINARY_USER_LIST : hitIdentities;
        strategyParam.getResultInfo().setIdentityEnums(hitIdentities);
        inputIdentities.retainAll(hitIdentities);
        if (!inputIdentities.isEmpty()) {
            return createSuccessResult(strategyParam, String.format("[身份结果:%s,配置数据:%s", hitIdentities, conditionConfig.getValue1()));
        }
        return createFailedResult(strategyParam, String.format("[身份结果:%s,配置数据:%s", hitIdentities, conditionConfig.getValue1()));
    }
}
