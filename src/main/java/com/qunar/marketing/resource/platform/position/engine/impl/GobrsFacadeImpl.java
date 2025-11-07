package com.qunar.marketing.resource.platform.position.engine.impl;

import com.gobrs.async.core.config.ConfigFactory;
import com.gobrs.async.core.config.GobrsAsyncRule;
import com.gobrs.async.core.engine.RuleThermalLoad;
import com.gobrs.async.core.task.AsyncTask;
import com.google.common.base.Preconditions;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.config.ThreadPoolConfig;
import com.qunar.marketing.resource.platform.engine.service.RuleEngineService;
import com.qunar.marketing.resource.platform.position.controller.BeanUtil;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.ExpressionTask;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.BizStrategy;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.engine.StrategyContainer;
import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.StrategyGroupEndStrategy;
import com.qunar.marketing.resource.platform.position.engine.vo.ActivityHistoryCacheInfo;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Slf4j
public class GobrsFacadeImpl implements GobrsFacade {

    private final Map<String, ExecutorService> posThreadPools = new ConcurrentHashMap<>();

    private final Map<String, ExecutorService> resourcePositionThreadPool = new ConcurrentHashMap<>();

    @Autowired
    private ConfigFactory configFactory;


    @Autowired
    private ActivityService activityService;

    @Autowired(required = false)
    private RuleThermalLoad ruleLoader;

    @Autowired
    private ConfigurableApplicationContext applicationContext;

    @Resource
    private RuleEngineService ruleEngineService;


    private static final Map<String, Map<Object, StrategyInstanceConfig>> STRATEGY_CONDITION_CONFIG = new ConcurrentHashMap<>();

    @Override
    public String getRuleExpression(String ruleName) {
        return configFactory.getProcessRules().get(ruleName).getContent();
    }

    public static void registerBeanConfig(String strategyId, Integer version, Object strategyBean, StrategyInstanceConfig conditionConfig) {
        String key = strategyId + "_" + version;
        Map<Object, StrategyInstanceConfig> configMap = STRATEGY_CONDITION_CONFIG.get(key);
        if (configMap == null) {
            configMap = new ConcurrentHashMap<>();
            STRATEGY_CONDITION_CONFIG.put(key, configMap);
        }
        configMap.putIfAbsent(strategyBean, conditionConfig);
    }


    public static Map<Object, StrategyInstanceConfig> getActivityVersionStrategyBeanConditionConfigs(String activityCode, Integer version) {
        String key = activityCode + "_" + version;
        Map<Object, StrategyInstanceConfig> configMap = STRATEGY_CONDITION_CONFIG.get(key);
        if (configMap == null) {
            throw new IllegalArgumentException("getStrategyBeanConditionConfig not found: " + key);
        }
        return configMap;
    }


    @Override
    public ExecutorService getOrCreateStrategyThreadPool(String poolName) {
        ExecutorService threadPoolExecutor = posThreadPools.get(poolName);
        if (threadPoolExecutor != null) {
            return threadPoolExecutor;
        }
        //双重锁
        synchronized (poolName) {
            ExecutorService exist = posThreadPools.get(poolName);
            if (exist != null) {
                return exist;
            }
            ExecutorService executorService = ThreadPoolConfig.createExecutor(poolName, new ThreadPoolExecutor.AbortPolicy());
            posThreadPools.putIfAbsent(poolName, executorService);
            return executorService;
        }
    }

    @Override
    public ExecutorService getOrCreateResourcePositionThreadPool(String poolName) {
        ExecutorService threadPoolExecutor = resourcePositionThreadPool.get(poolName);
        if (threadPoolExecutor != null) {
            return threadPoolExecutor;
        }
        //双重锁
        synchronized (poolName.intern()) {
            ExecutorService exist = resourcePositionThreadPool.get(poolName);
            if (exist != null) {
                return exist;
            }
            ExecutorService executorService = ThreadPoolConfig.createExecutor(poolName, new ThreadPoolExecutor.AbortPolicy());
            resourcePositionThreadPool.putIfAbsent(poolName, executorService);
            return executorService;
        }
    }

    /**
     * 从数据库或者缓存得到策略列表
     */
    private List<PromoteActivityStrategyHistoryDomain> sortStrategyHistoryDomains(String activityCode, Integer version) {
        //缓存读取cache数据
        List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains = getStrategyHistoryDomains(activityCode, version);
        if (CollectionUtils.isEmpty(strategyHistoryDomains)) {
            return Collections.emptyList();
        }
        //策略排序，保证每次生成的rule内容是幂等的
        strategyHistoryDomains.sort(Comparator.comparing(PromoteActivityStrategyHistoryDomain::getId));
        return strategyHistoryDomains;
    }


    private List<PromoteActivityStrategyHistoryDomain> getStrategyHistoryDomains(String activityCode, Integer version) {
        ActivityHistoryCacheInfo cacheInfo = activityService.getActivityCache(activityCode, version, true);
        if (cacheInfo == null) {
            return null;
        }
        return cacheInfo.getStrategyHistoryDomains();
    }


    @Override
    public void loadRule(String activityCode, Integer version, Boolean force) {
        //从缓存中读取去重后的策略信息
        List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains = sortStrategyHistoryDomains(activityCode, version);
        //生成调度表达式
        createActivityVersionRuleExpression(activityCode, version, strategyHistoryDomains);
        ruleEngineService.loadRule(activityCode, version, strategyHistoryDomains);
    }


    public void loadRuleTest(String activityCode, Integer version) {
        String activityKey = activityService.getActivityCacheKey(activityCode, version);
        ActivityHistoryCacheInfo activityHistoryCacheInfo = activityService.runtimeActivityCacheInfoBackUp(activityKey);
        List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains = activityHistoryCacheInfo.getStrategyHistoryDomains();
        //策略排序，保证每次生成的rule内容是幂等的
        strategyHistoryDomains.sort(Comparator.comparing(PromoteActivityStrategyHistoryDomain::getId));
        ruleEngineService.loadRule(activityCode, version, strategyHistoryDomains);
    }


    /**
     * 得到某个活动的规则表达式
     */
    private void createActivityVersionRuleExpression(String activityCode, Integer version, List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains) {
        for (PromoteActivityStrategyHistoryDomain strategyHistoryDomain : strategyHistoryDomains) {
            String finalRuleName = "rule_strategy_" + strategyHistoryDomain.getId();
            try {
                if (ruleExist(finalRuleName)) {
                    log.info("规则已加载过:活动Code:{},活动版本:{},finalRuleName:{}", activityCode, version, finalRuleName);
                    continue;
                }
                log.info("规则没有载过,进行加载:活动Code:{} 活动版本:{} finalRuleName:{}", activityCode, version, finalRuleName);
                QMonitor.recordOne("resource_rule_load_new_one");

                // 策略组表达式，并且项spring注册bean
                Map<Object, StrategyInstanceConfig> beanCrowdConfigMapping = Maps.newHashMap();
                String strategyGroupRuleExpression = generateActivityStrategyExpression(strategyHistoryDomain, beanCrowdConfigMapping);
                if (RuleEngineService.loadSwitch && StringUtils.isEmpty(strategyGroupRuleExpression)) {
                    log.info("规则加载crowd_config为空, id={}, activityCode={}, activityVersion={}", strategyHistoryDomain.getId(), strategyHistoryDomain.getActivityCode(), strategyHistoryDomain.getActivityVersion());
                    QMonitor.recordOne("resource_rule_load_crowd_config_empty");
                    continue;
                }

                //处理表达式的活动策略组END对象
                Object key = applicationContext.getBean(StrategyGroupEndStrategy.STRATEGY_GROUP_END_STRATEGY_GROUP_NAME);
                StrategyInstanceConfig strategyInstanceConfig = buildStrategyInstanceConfig(strategyHistoryDomain.getId(), strategyHistoryDomain.getActivityCode(), strategyHistoryDomain.getActivityVersion(), null);
                beanCrowdConfigMapping.put(key, strategyInstanceConfig);
                strategyGroupRuleExpression = strategyGroupRuleExpression.replaceAll("END", StrategyGroupEndStrategy.STRATEGY_GROUP_END_STRATEGY_GROUP_NAME);

                // 获得指向当前策略组决策策略的前置策略列表bean名称
                updateStrategyPreCondition(beanCrowdConfigMapping, strategyGroupRuleExpression);

                // registerBeanConfig
                for (Map.Entry<Object, StrategyInstanceConfig> entry : beanCrowdConfigMapping.entrySet()) {
                    registerBeanConfig(strategyHistoryDomain.getId() + "", 0, entry.getKey(), entry.getValue());
                }
                // load 活动规则
                loanActivityRule(strategyGroupRuleExpression, finalRuleName);
            } catch (Exception e) {
                log.error("活动Code:{} 活动版本:{} finalRuleName:{}加载失败", activityCode, version, finalRuleName, e);
                QMonitor.recordOne("create_activity_version_rule_expression_error");
            }

        }
    }

    /**
     * 更新每个策略的前置条件
     */
    private void updateStrategyPreCondition(Map<Object, StrategyInstanceConfig> beanCrowdConfigMapping, String strategyGroupRuleExpression) {
        String[] snipptes = strategyGroupRuleExpression.split(";");
        for (String snip : snipptes) {
            String[] arr = snip.split("->");
            rule(beanCrowdConfigMapping, arr);
        }

    }

    private void rule(Map<Object, StrategyInstanceConfig> beanCrowdConfigMapping, String[] arr) {
        for (int i = 1; i < arr.length; i++) {
            String beanName = arr[i];
            Object bean = applicationContext.getBean(beanName);
            StrategyInstanceConfig config = beanCrowdConfigMapping.get(bean);
            if (CollectionUtils.isEmpty(config.getBeanNames())) {
                config.setBeanNames(Lists.newArrayList(arr[i - 1]));
            } else {
                addrRule(arr, i, config);
            }

        }
    }

    private void addrRule(String[] arr, int i, StrategyInstanceConfig config) {
        if (!config.getBeanNames().contains(arr[i - 1])) {
            config.getBeanNames().add(arr[i - 1]);
        }
    }


    public void loanActivityRule(String activityRuleExpression, String finalRuleName) {
        GobrsAsyncRule r = new GobrsAsyncRule();

        r.setName(finalRuleName);
        r.setContent(activityRuleExpression);
        r.setCostLogabled(false);
        r.setCatchable(false);
        r.setTaskInterrupt(false);

        ruleLoader.load(r);
        configFactory.addRule(finalRuleName, r);
    }

    @Override
    public boolean ruleExist(String ruleName) {
        return configFactory.getProcessRules().containsKey(ruleName);
    }

    @Override
    public Object dynamicCopyAsyncTask(String originBeanName, String newBeanName) {
        AsyncTask asyncTask = applicationContext.getBean(originBeanName, AsyncTask.class);
        if (asyncTask == null) {
            throw new IllegalArgumentException("动态任务" + originBeanName + "不存在");
        }
        //注册新bean
        return BeanUtil.registerBean(applicationContext, newBeanName, asyncTask.getClass());
    }

    /**
     * 生成活动策略组任务表达式表达式
     */
    private String generateActivityStrategyExpression(PromoteActivityStrategyHistoryDomain strategyHistoryDomain, Map<Object, StrategyInstanceConfig> conditionConfigMap) {
        String strategyGroupCrowdConfig = strategyHistoryDomain.getCrowdConfig();
        CrowdCondition crowdCondition = JsonUtils.fromJson(strategyGroupCrowdConfig, CrowdCondition.class);
        if (RuleEngineService.loadSwitch && (Objects.isNull(crowdCondition) || CollectionUtils.isEmpty(crowdCondition.getCrowdConditions()))) {
            return null;
        }
        if (crowdCondition == null) {
            log.error(String.format("strategy expression error, strategyHistoryDomain id:%s, activityCode:%s, activityVersion:%s, raw string:%s ",
                    strategyHistoryDomain.getId(), strategyHistoryDomain.getActivityCode(), strategyHistoryDomain.getActivityVersion(), strategyGroupCrowdConfig));
            throw new IllegalArgumentException(String.format("generateActivityStrategyExpression error, strategyHistoryDomain id:%s, activityCode:%s, activityVersion:%s",
                    strategyHistoryDomain.getId(), strategyHistoryDomain.getActivityCode(), strategyHistoryDomain.getActivityVersion()));
        }

        // 遍历每一个condition，并且根据当前索引的bean，来动态的生成bean.
        AtomicInteger filterAtomicNumber = new AtomicInteger(0);
        Map<String, String> beansNameMap = new HashMap<>();
        List<String> ruleSymbols = generateBeanAndExpression(strategyHistoryDomain, crowdCondition, filterAtomicNumber, conditionConfigMap, beansNameMap);
        //((A OR B))
        //转换成后缀表达式
        return ExpressionTask.generateRule(ruleSymbols);
    }


    private StrategyInstanceConfig buildStrategyInstanceConfig(Long strategyId, String activityCode, Integer version, ConditionConfig conditionConfig) {
        StrategyInstanceConfig result = new StrategyInstanceConfig();
        result.setStrategyId(strategyId);
        result.setActivityCode(activityCode);
        result.setActivityVersion(version);
        result.setConditionConfig(conditionConfig);
        return result;
    }

    @Override
    public void initRules() {
        List<PromoteActivityHistoryDomain> activityHistoryDomains = activityService.getAvailablePromoteActivityHistoryDomains();
        if (CollectionUtils.isEmpty(activityHistoryDomains)) {
            log.info("No available activity history");
            QMonitor.recordOne("update_activity_rule_no_position_warn");
            return;
        }
        for (PromoteActivityHistoryDomain activityHistoryDomain : activityHistoryDomains) {
            try {
                loadRule(activityHistoryDomain.getCode(), activityHistoryDomain.getVersion(), false);
                QMonitor.recordOne("update_resource_activity_rule_success");
            } catch (Throwable throwable) {
                log.error("系统启动初始化活动信息错误 name:{}, code:{}, version:{}", activityHistoryDomain.getName(), activityHistoryDomain.getCode(), activityHistoryDomain.getVersion(), throwable);
                QMonitor.recordOne("update_resource_activity_rule_start_init_error");
            }
        }
    }


    /**
     * 动态生成bean和 gobrs-async的表达式
     */
    private List<String> generateBeanAndExpression(PromoteActivityStrategyHistoryDomain strategyHistoryDomain, CrowdCondition crowdConditionGroup, AtomicInteger atomicInteger, Map<Object, StrategyInstanceConfig> paramConfigMap, Map<String, String> beansNameMap) {
        if (CollectionUtils.isEmpty(crowdConditionGroup.getCrowdConditions())) {
            String taskBean = beansNameMap.get(crowdConditionGroup.getCode());
            //根据code找到当前版本的注册bean.如果没有的话， 那么就直接使用; 并解析参数,conditionConfig对象里；
            if (taskBean == null) {
                Preconditions.checkArgument(StringUtils.isNotBlank(crowdConditionGroup.getCode()),
                        "activityCode=%s activityVersion=%s crowdCondition code is blank", strategyHistoryDomain.getActivityCode(), strategyHistoryDomain.getActivityVersion());
                BizStrategy bizStrategy = StrategyContainer.getStrategy(crowdConditionGroup.getCode());
                //已经存在,则直接使用，否则创建
                StrategyInstanceConfig instanceConfig = buildStrategyInstanceConfig(strategyHistoryDomain.getId(), strategyHistoryDomain.getActivityCode(), strategyHistoryDomain.getActivityVersion(), crowdConditionGroup.getConditionConfig());
                paramConfigMap.put(bizStrategy, instanceConfig);
                beansNameMap.put(crowdConditionGroup.getCode(), crowdConditionGroup.getCode());
                return Lists.newArrayList(crowdConditionGroup.getCode());
            } else {
                //生成task bean
                String processorName = crowdConditionGroup.getCode() + "_" + atomicInteger.getAndAdd(1);
                Object newTask = dynamicCopyAsyncTask(crowdConditionGroup.getCode(), processorName);
                StrategyInstanceConfig instanceConfig = buildStrategyInstanceConfig(strategyHistoryDomain.getId(), strategyHistoryDomain.getActivityCode(), strategyHistoryDomain.getActivityVersion(), crowdConditionGroup.getConditionConfig());
                paramConfigMap.put(newTask, instanceConfig);
                beansNameMap.put(crowdConditionGroup.getCode(), processorName);
                return Lists.newArrayList(processorName);
            }

        }
        List<String> strings = new ArrayList<>();
        String nowRel = crowdConditionGroup.getRel();

        boolean second = false;
        strings.add("(");
        for (CrowdCondition crowdCondition : crowdConditionGroup.getCrowdConditions()) {
            if (second) {
                strings.add(nowRel);
            }
            strings.addAll(generateBeanAndExpression(strategyHistoryDomain, crowdCondition, atomicInteger, paramConfigMap, beansNameMap));
            second = true;
        }
        strings.add(")");
        return strings;
    }

}
