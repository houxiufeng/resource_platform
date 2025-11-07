package com.qunar.marketing.resource.platform.engine.service;

import com.gobrs.async.core.GobrsAsync;
import com.gobrs.async.core.common.domain.AsyncParam;
import com.gobrs.async.core.config.ConfigFactory;
import com.gobrs.async.core.config.GobrsAsyncRule;
import com.gobrs.async.core.engine.RuleThermalLoad;
import com.gobrs.async.core.task.AsyncTask;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.api.CompletableFutureTemplate;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.engine.service.rule.AbstractRuleStrategy;
import com.qunar.marketing.resource.platform.position.controller.BeanUtil;
import com.qunar.marketing.resource.platform.position.demo.ExpressionTask;
import com.qunar.marketing.resource.platform.position.demo.RuleExpression;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * @Author zichengc.li
 * @Date 2024/12/16 11:40
 * @Description 规则处理引擎
 */
@Slf4j
@Service
public class RuleEngineService {

    public static final String STRATEGY_ID = "strategy_id_";

    private static final Map<String, Map<Object, RuleConfig>> STRATEGY_CONDITION_CONFIG = new ConcurrentHashMap<>();

    private static final Map<Long, List<String>> STRATEGY_RULE_LINK_CONFIG = new ConcurrentHashMap<>();

    private static final Map<String, Long> STRATEGY_RULE_NAME_COUNT = new ConcurrentHashMap<>();

    @QMapConfig(value = "resource.properties", key = "gobrs_async_get_timeout", defaultValue = "700")
    private long asyncTimeout = 700L;

    @QMapConfig(value = "resource.properties", key = "gobrs_async_batch_get_timeout", defaultValue = "700")
    private long asyncBatchTimeout = 1000L;

    @QMapConfig(value = "resource.properties", key = "gobrs_rule_load_async_switch", defaultValue = "true")
    public static boolean loadSwitch;

    @QMapConfig(value = "resource.properties", key = "gobrs_rule_load_exist_judge_switch", defaultValue = "true")
    private boolean existSwitch;

    @Resource(name = "grbrsAsyncBatchGetExecutor")
    private ExecutorService grbrsAsyncBatchGetExecutor;

    @Resource
    private GobrsAsync gobrsAsync;

    @Autowired(required = false)
    private RuleThermalLoad ruleLoader;

    @Resource
    private ConfigFactory configFactory;

    @Autowired
    private ConfigurableApplicationContext applicationContext;

    @Resource
    private Map<String, AbstractRuleStrategy> abstractRuleStrategyMap;


    /**
     * 执行规则引擎
     *
     * @param ruleContext 规则请求上下文
     * @return true：所有规则执行通过
     */
    public boolean execute(RuleContext ruleContext) {
        long startTime = System.currentTimeMillis();
        try {
            // 获取gobrs规则名
            List<String> gobrsRuleNames = STRATEGY_RULE_LINK_CONFIG.get(ruleContext.getStrategyId());
            if (CollectionUtils.isEmpty(gobrsRuleNames)) {
                log.info("规则引擎名获取为空：用户名={}，设备id={}，资源位code={}，活动code={}，策略id={}", ruleContext.getReqContext().getUserName()
                        , ruleContext.getReqContext().getDiversionIdentification(), ruleContext.getResourceCode(), ruleContext.getActivityCode(), ruleContext.getStrategyId());
                QMonitor.recordOne("rule_engine_get_gobrs_rule_name_empty", ImmutableMap.of("resourceCode", ruleContext.getResourceCode()));
                return true;
            }

            // 异步执行gobrs规则引擎
            CompletableFuture.allOf(gobrsRuleNames.stream().map(gobrsRuleName -> CompletableFutureTemplate.orTimeout(CompletableFuture.runAsync(() -> {
                ruleContext.getRuleResultMap().put(gobrsRuleName, Lists.newArrayList());
                // 开始执行引擎
                gobrsAsync.go(gobrsRuleName, (AsyncParam<RuleContext>) () -> ruleContext, asyncTimeout);
            }, grbrsAsyncBatchGetExecutor), Duration.ofMillis(asyncBatchTimeout)).exceptionally(throwable -> {
                QMonitor.recordOne("rule_engine_batch_get_rule_timeout", ImmutableMap.of("resourceCode", ruleContext.getResourceCode()));
                return null;
            })).toArray(CompletableFuture[]::new)).join();

            // 处理结果（true：规则执行通过）
            boolean ruleResult = handleResult(ruleContext.getRuleResultMap());

            log.info("规则引擎执行结果：{}，用户名={}，设备id={}，资源位code={}，活动code={}，策略id={}，执行结果={}", ruleResult, ruleContext.getReqContext().getUserName()
                    , ruleContext.getReqContext().getDiversionIdentification(), ruleContext.getResourceCode(), ruleContext.getActivityCode(), ruleContext.getStrategyId(), printRuleRuleLog(ruleContext.getRuleResultMap()));
            QMonitor.recordOne("rule_engine_execute_result_" + ruleResult, ImmutableMap.of("resourceCode", ruleContext.getResourceCode()));
            return ruleResult;
        } catch (Exception exception) {
            log.info("规则引擎执行异常：ruleContext={}", JsonUtils.toJson(ruleContext), exception);
            QMonitor.recordOne("rule_engine_execute_error", ImmutableMap.of("resourceCode", ruleContext.getResourceCode()));
            return false;
        } finally {
            QMonitor.recordOne("rule_engine_execute_process", ImmutableMap.of("resourceCode", ruleContext.getResourceCode()));
            QMonitor.recordQuantile("rule_engine_execute_time_process_" + ruleContext.getResourceCode(), System.currentTimeMillis() - startTime);
        }
    }


    /**
     * 初始化加载规则配置
     *
     * @param activityCode    活动code
     * @param activityVersion 活动版本
     * @param strategyConfigs 策略列表
     */
    public void loadRule(String activityCode, Integer activityVersion, List<PromoteActivityStrategyHistoryDomain> strategyConfigs) {
        if (!loadSwitch) {
            return;
        }

        for (PromoteActivityStrategyHistoryDomain strategyConfig : strategyConfigs) {
            String ruleName = getGobrsRuleName(strategyConfig.getId());
            try {
                // 判断规则配置 是否加载过
                if (existSwitch && existRule(strategyConfig.getId())) {
                    QMonitor.recordOne("rule_strategy_already_loaded");
                    continue;
                }
                Map<Object, RuleConfig> ruleConfigMap = Maps.newHashMap();

                // 生成规则表达式的执行链路（例如：identifyRule->abTestRule;identifyRule_0->abTestRule_1;）
                String ruleExpressionLinks = generateRuleExpressionLinks(strategyConfig, ruleConfigMap);
                if (StringUtils.isEmpty(ruleExpressionLinks)) {
                    QMonitor.recordOne("rule_strategy_expression_empty");
                    continue;
                }

                // 将规则配置塞进 缓存Map
                for (Map.Entry<Object, RuleConfig> entry : ruleConfigMap.entrySet()) {
                    loadRuleConfigToCache(strategyConfig.getId(), entry.getKey(), entry.getValue());
                }

                // 将规则配置塞进 Gobrs容器
                loadRuleConfigToGobrs(ruleExpressionLinks, ruleName, strategyConfig.getId());

                log.info("规则策略加载成功, 活动Code={}, 活动版本={}, 规则名={}", activityCode, activityVersion, ruleName);
                QMonitor.recordOne("rule_strategy_load_success");
            } catch (Exception e) {
                log.error("规则策略加载异常, 活动Code={}, 活动版本={}, 规则名={}", activityCode, activityVersion, ruleName, e);
                QMonitor.recordOne("rule_strategy_load_error");
            }
        }
    }


    /**
     * 校验策略规则是否已加载
     *
     * @param strategyId 策略id
     * @return
     */
    public boolean existRule(long strategyId) {
        return STRATEGY_CONDITION_CONFIG.containsKey(STRATEGY_ID + strategyId);
    }


    /**
     * 处理规则结果
     *
     * @param ruleResultMap
     * @return
     */
    public boolean handleResult(Map<String, List<RuleResult>> ruleResultMap) {
        for (Map.Entry<String, List<RuleResult>> entry : ruleResultMap.entrySet()) {
            // 判断结果数量是否能对上规则链路数量（超时情况下，结果list中会漏掉）
            if (entry.getValue().size() != STRATEGY_RULE_NAME_COUNT.get(entry.getKey())) {
                // 数量对不上，直接当作失败处理，跳过当前链路判断
                continue;
            }
            // 判断规则链路是否全部执行通过
            boolean hit = entry.getValue().stream().allMatch(RuleResult::isRuleResult);
            if (hit) {
                return true;
            }
        }
        return false;
    }


    /**
     * 生成规则表达式的执行链路
     *
     * @param strategyConfig
     * @param ruleConfigMap
     * @return
     */
    private String generateRuleExpressionLinks(PromoteActivityStrategyHistoryDomain strategyConfig, Map<Object, RuleConfig> ruleConfigMap) {
        // 反序列化规则配置
        RuleExpression ruleExpression = JsonUtils.fromJson(strategyConfig.getRuleConfig(), RuleExpression.class);
        if (ruleExpression == null || CollectionUtils.isEmpty(ruleExpression.getRuleExpressions())) {
            log.info("generate_rule_expression_links_parse_error, strategyConfig={}", JsonUtils.toJson(strategyConfig));
            return null;
        }
        AtomicInteger filterAtomicNumber = new AtomicInteger(0);
        Map<String, String> beansNameMap = new HashMap<>();

        // 生成规则表达式，例如：((identifyRule AND abTestRule) OR (identifyRule_0 AND abTestRule_1))
        List<String> ruleSymbols = generateBeanAndExpression(strategyConfig, ruleExpression, filterAtomicNumber, ruleConfigMap, beansNameMap);

        // 规则格式转换，例如：identifyRule->abTestRule;identifyRule_0->abTestRule_1;
        return ExpressionTask.generateRule(ruleSymbols).replaceAll("->END", "");
    }


    /**
     * 动态生成bean和 gobrs-async的表达式
     *
     * @param strategyConfig
     * @param ruleExpression
     * @param atomicInteger
     * @param ruleConfigMap
     * @param beansNameMap
     * @return
     */
    private List<String> generateBeanAndExpression(PromoteActivityStrategyHistoryDomain strategyConfig, RuleExpression ruleExpression, AtomicInteger atomicInteger, Map<Object, RuleConfig> ruleConfigMap, Map<String, String> beansNameMap) {
        String ruleCode = ruleExpression.getCode();

        if (CollectionUtils.isEmpty(ruleExpression.getRuleExpressions())) {
            // 判断规则策略是否注册过
            if (beansNameMap.containsKey(ruleCode)) {
                // 注册过，则创建一个新的规则策略，并注入ruleConfigMap
                String newRuleCode = ruleCode + "_" + atomicInteger.getAndAdd(1);
                Object newRuleStrategy = createRuleStrategy(ruleCode, newRuleCode);
                RuleConfig ruleConfig = buildRuleConfig(newRuleCode, strategyConfig, ruleExpression);
                ruleConfigMap.put(newRuleStrategy, ruleConfig);
                beansNameMap.put(ruleCode, newRuleCode);
                return Lists.newArrayList(newRuleCode);
            } else {
                // 未注册，则延用初始的规则策略，并注入ruleConfigMap
                Preconditions.checkArgument(StringUtils.isNotBlank(ruleCode), "activityCode=%s activityVersion=%s crowdCondition code is blank", strategyConfig.getActivityCode(), strategyConfig.getActivityVersion());
                Object ruleStrategy = getRuleStrategyByCode(ruleCode);
                RuleConfig ruleConfig = buildRuleConfig(ruleCode, strategyConfig, ruleExpression);
                ruleConfigMap.put(ruleStrategy, ruleConfig);
                beansNameMap.put(ruleCode, ruleCode);
                return Lists.newArrayList(ruleCode);
            }
        }

        List<String> strings = new ArrayList<>();
        String nowRel = ruleExpression.getRel();

        boolean second = false;
        strings.add("(");
        for (RuleExpression crowdCondition : ruleExpression.getRuleExpressions()) {
            if (second) {
                strings.add(nowRel);
            }
            strings.addAll(generateBeanAndExpression(strategyConfig, crowdCondition, atomicInteger, ruleConfigMap, beansNameMap));
            second = true;
        }
        strings.add(")");
        return strings;
    }


    private RuleConfig buildRuleConfig(String ruleCode, PromoteActivityStrategyHistoryDomain strategyConfig, RuleExpression ruleExpression) {
        RuleConfig ruleConfig = new RuleConfig();
        ruleConfig.setRuleBeanCode(ruleCode);
        ruleConfig.setStrategyId(strategyConfig.getId());
        ruleConfig.setActivityCode(strategyConfig.getActivityCode());
        ruleConfig.setActivityVersion(strategyConfig.getActivityVersion());
        ruleConfig.setConditionList(ruleExpression.getConditionList());
        return ruleConfig;
    }


    public Object createRuleStrategy(String originBeanName, String newBeanName) {
        AsyncTask asyncTask = applicationContext.getBean(originBeanName, AsyncTask.class);
        if (asyncTask == null) {
            throw new IllegalArgumentException("动态任务" + originBeanName + "不存在");
        }
        //注册新bean
        return BeanUtil.registerBean(applicationContext, newBeanName, asyncTask.getClass());
    }


    public static void loadRuleConfigToCache(Long strategyId, Object strategyBean, RuleConfig ruleConfig) {
        String key = STRATEGY_ID + strategyId;
        Map<Object, RuleConfig> configMap = STRATEGY_CONDITION_CONFIG.get(key);
        if (configMap == null) {
            configMap = new ConcurrentHashMap<>();
            STRATEGY_CONDITION_CONFIG.put(key, configMap);
        }
        configMap.put(strategyBean, ruleConfig);
    }


    public void loadRuleConfigToGobrs(String activityRuleExpression, String finalRuleName, long strategyId) {
        log.info("初始化加载策略规则链路，策略id={}，规则链路={}", strategyId, activityRuleExpression);
        // 将多条规则链拆分开（identifyRule->abTestRule;identifyRule_0->abTestRule_1;）
        List<String> ruleLinks = Arrays.stream(activityRuleExpression.split(";")).collect(Collectors.toList());

        List<String> ruleNameList = Lists.newArrayList();
        for (int i = 0; i < ruleLinks.size(); i++) {
            GobrsAsyncRule r = new GobrsAsyncRule();
            String ruleName = finalRuleName + i;
            r.setName(ruleName);
            r.setContent(ruleLinks.get(i));
            r.setCostLogabled(false);
            r.setCatchable(false);
            r.setTaskInterrupt(false);
            // 配置注入到gobrs
            ruleLoader.load(r);
            configFactory.addRule(ruleName, r);
            ruleNameList.add(ruleName);
            // 计算每个规则链路对应的规则数量
            Long count = Arrays.stream(ruleLinks.get(i).split(CommonConstant.RIGHT_ARROW)).count();
            STRATEGY_RULE_NAME_COUNT.put(ruleName, count);
        }
        // 将 策略id与gobrs规则名 的映射关系缓存起来
        STRATEGY_RULE_LINK_CONFIG.put(strategyId, ruleNameList);
    }


    public static RuleConfig getRuleConfig(Long strategyId, Object object) {
        String key = STRATEGY_ID + strategyId;
        Map<Object, RuleConfig> configMap = STRATEGY_CONDITION_CONFIG.get(key);
        if (MapUtils.isEmpty(configMap)) {
            log.info("get_rule_config_map_empty, key={}", key);
            QMonitor.recordOne("get_rule_config_map_empty");
            return null;
        }
        return configMap.get(object);
    }


    private String printRuleRuleLog(Map<String, List<RuleResult>> ruleResultMap) {
        // frequencyRule[true]——>identityRule[true]——>abTestRule[false：未命中实验,配置桶A,命中桶B];
        StringBuilder stringBuffer = new StringBuilder();
        for (List<RuleResult> value : ruleResultMap.values()) {
            String ruleExecuteResult = value.stream()
                    .map(item -> item.isRuleResult() ? item.getRuleStrategy() + "[true]" : item.getRuleStrategy() + "[false：" + item.getRuleFailReason() + "]")
                    .collect(Collectors.joining("—>"));
            stringBuffer.append(ruleExecuteResult).append(";   ");
        }
        return stringBuffer.toString();
    }


    /**
     * 获取规则策略
     *
     * @param ruleName 规则code
     * @return
     */
    public AbstractRuleStrategy getRuleStrategyByCode(String ruleName) {
        return abstractRuleStrategyMap.get(ruleName);
    }


    /**
     * 获取Gobrs规则名
     *
     * @param strategyId 策略id
     * @return
     */
    public String getGobrsRuleName(long strategyId) {
        return CommonConstant.RULE_NAME_PREFIX + strategyId;
    }


}
