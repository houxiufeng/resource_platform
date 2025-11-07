package com.qunar.marketing.resource.platform.api.service;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.api.CompletableFutureTemplate;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.common.support.SystemCacheManager;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.model.ActionExecuteResult;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleExecuteResult;
import com.qunar.marketing.resource.platform.engine.service.ActionEngineService;
import com.qunar.marketing.resource.platform.engine.service.RuleEngineService;
import com.qunar.marketing.resource.platform.position.config.ResourceModuleConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.BackupEnum;
import com.qunar.marketing.resource.platform.position.enums.PositionTypeEnum;
import com.qunar.marketing.resource.platform.position.model.Schema;
import com.qunar.marketing.resource.platform.position.model.TimePeriodContent;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import com.qunar.marketing.resource.platform.utils.GobrsUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.tc.qtracer.QTracer;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig.loopCountExpireSeconds;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.*;
import static com.qunar.marketing.resource.platform.position.model.Schema.Field.MODE_MULTIPLE;
import static com.qunar.marketing.resource.platform.position.model.Schema.Field.TYPE_INPUT;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 10:11
 * @Description 资源位主流程处理
 */
@Slf4j
@Service
public class ResourceProcessService<T extends ContentCommonConfigVo> {

    @QMapConfig(value = "pos_activity_config.properties", key = "pos_submit_future_execute_timeout_mill", defaultValue = "1000")
    private Long posSubmitFutureExecuteTimeoutMill = 1000L;

    @Resource
    private GobrsFacade gobrsFacade;

    @Resource
    private RedisManager redisManager;

    @Resource
    private MybatisManager mybatisManager;

    @Resource
    private RuleEngineService ruleEngineService;

    @Resource
    private SystemCacheManager systemCacheManager;

    @Resource
    private ActionEngineService actionEngineService;

    @Resource
    private RenderProcessService renderProcessService;

    @Resource
    private ActivityProcessService activityProcessService;

    @Resource
    private FrequencyProcessService frequencyProcessService;


    /**
     * 获取资源位处理结果
     *
     * @param reqContext 请求参数
     * @return
     * @throws ServiceException
     */
    public ResourceGroupResult<T> getResourcePositionResult(UserRequestContext reqContext, ResourcePositionDomain resourcePositionConfig) throws ServiceException {
        long startTime = System.currentTimeMillis();
        try {
            // 处理 资源位
            if (PositionTypeEnum.COMMON.getCode().equals(resourcePositionConfig.getIsGroup())) {
                QMonitor.recordOne("get_resource_position_result_req_common", ImmutableMap.of("posCode", reqContext.getResourcePosCode()));
                return processResourcePosition(reqContext, resourcePositionConfig);
            }

            // 处理 资源位组
            QMonitor.recordOne("get_resource_position_result_req_group", ImmutableMap.of("posCode", reqContext.getResourcePosCode()));
            return processResourcePositionGroup(reqContext, resourcePositionConfig);
        } catch (ServiceException e) {
            log.info("get_resource_position_result_service_end, userName={}, identifierId={}, posCode={}", reqContext.getUserName(), reqContext.getDiversionIdentification(), reqContext.getResourcePosCode());
            QMonitor.recordOne("get_resource_position_result_service_end");
            throw e;
        } catch (Exception e) {
            log.error("get_resource_position_result_error, reqContext={}", JsonUtils.toJson(reqContext), e);
            QMonitor.recordOne("get_resource_position_result_error", ImmutableMap.of("posCode", reqContext.getResourcePosCode()));
        } finally {
            QMonitor.recordQuantile("get_resource_position_result_total_" + reqContext.getResourcePosCode(), System.currentTimeMillis() - startTime);
        }
        return null;
    }

    /**
     * 资源位组处理
     *
     * @param reqContext             请求参数
     * @param resourcePositionConfig 资源位配置
     * @return
     * @throws ServiceException
     */
    private ResourceGroupResult<T> processResourcePositionGroup(UserRequestContext reqContext, ResourcePositionDomain resourcePositionConfig) throws ServiceException {
        // 处理资源位组
        List<String> posResourceCodes = Arrays.stream(resourcePositionConfig.getGroupResourceCodes().split(",")).filter(StringUtils::isNotBlank).collect(Collectors.toList());
        List<CompletableFuture<ResourceGroupResult<T>>> futureWrappers = posResourceCodes.stream().map(posCode -> CompletableFutureTemplate.orTimeout(CompletableFuture.supplyAsync(() ->
                                // 异步处理每个资源位
                                asyncResourcePosition(reqContext, posCode)
                        , getGroupPosExecutor(reqContext.getResourcePosCode())), Duration.ofMillis(ResourcePropertyConfig.groupItemTimeout))
                .exceptionally(timeout -> {
                    log.error("group_item_get_error, userRequestContext={}", JsonUtils.toJson(reqContext));
                    QMonitor.recordOne("group_item_get_timeout", ImmutableMap.of("posCode", posCode));
                    return null;
                })).collect(Collectors.toList());

        // 等待所有任务执行完毕
        List<ResourceResult<T>> resources = futureWrappers.stream()
                .map(CompletableFuture::join)
                .filter(Objects::nonNull)
                .filter(x -> CollectionUtils.isNotEmpty(x.getResources()))
                .flatMap(x -> x.getResources().stream()).collect(Collectors.toList());

        // 校验资源位组下面的资源位是否都返回
        checkGroupResult(resources, posResourceCodes, resourcePositionConfig, reqContext.getUserName());

        // 组装并返回资源位组结果
        ResourceGroupResult<T> resourceGroupResult = new ResourceGroupResult<>();
        resourceGroupResult.setResources(resources);
        resourceGroupResult.setGroupBackUpImage(resourcePositionConfig.getGroupBackImage());
        QMonitor.recordOne("get_resource_group_result_success", ImmutableMap.of("posCode", reqContext.getResourcePosCode()));
        return resourceGroupResult;
    }


    /**
     * 资源位处理
     *
     * @param reqContext     请求参数
     * @param resourceConfig 资源位配置
     * @return
     */
    public ResourceGroupResult<T> processResourcePosition(UserRequestContext reqContext, ResourcePositionDomain resourceConfig) throws ServiceException {
        long startTime = System.currentTimeMillis();
        try {
            // 前置处理
            preProcess(reqContext, resourceConfig);

            // 规则处理
            RuleExecuteResult ruleResult = getRuleExecuteResult(reqContext, resourceConfig);
            if (Objects.isNull(ruleResult)) {
                QMonitor.recordOne("process_resource_position_rule_null", ImmutableMap.of("posCode", resourceConfig.getCode()));
                return executeBackUp(resourceConfig, reqContext);
            }

            // 行为处理
            ActionExecuteResult actionResult = actionEngineService.execute(reqContext, resourceConfig, ruleResult);
            if (Objects.isNull(actionResult)) {
                QMonitor.recordOne("process_resource_position_action_null", ImmutableMap.of("posCode", resourceConfig.getCode()));
                return executeBackUp(resourceConfig, reqContext);
            }

            // 渲染处理
            ResourceGroupResult<T> renderResult = renderProcessService.render(reqContext, actionResult);

            // 后置处理
            postProcess(reqContext, actionResult, renderResult.getResources());

            QMonitor.recordOne("process_resource_position_success", ImmutableMap.of("posCode", resourceConfig.getCode()));
            return renderResult;
        } finally {
            QMonitor.recordQuantile("process_resource_position_total", System.currentTimeMillis() - startTime, ImmutableMap.of("posCode", resourceConfig.getCode()));
        }
    }


    /**
     * 异步处理每个资源位
     *
     * @param reqContext 请求参数
     * @param posCode    资源位code
     * @return
     */
    private ResourceGroupResult<T> asyncResourcePosition(UserRequestContext reqContext, String posCode) {
        long startTime = System.currentTimeMillis();
        try {
            UserRequestContext context = new UserRequestContext();
            BeanUtils.copyProperties(reqContext, context);
            context.setResourcePosCode(posCode);
            return processResourcePosition(context, getResourcePositionConfig(posCode));
        } catch (ServiceException e) {
            log.info("异步获取单个资源位失败, posCode={}, reqContext={}", posCode, JsonUtils.toJson(reqContext));
            QMonitor.recordOne("group_item_get_service_exception", ImmutableMap.of("posCode", posCode));
        } catch (Exception e) {
            log.error("异步获取单个资源位异常, posCode={}, reqContext={}", posCode, JsonUtils.toJson(reqContext), e);
            QMonitor.recordOne("group_item_get_error", ImmutableMap.of("posCode", posCode));
        } finally {
            QMonitor.recordQuantile("get_resource_group_result_total_" + posCode, System.currentTimeMillis() - startTime);
        }
        return null;
    }


    /**
     * 执行兜底逻辑
     *
     * @param resourcePositionConfig 资源位配置
     * @param reqContext             请求参数
     * @return
     */
    public ResourceGroupResult<T> executeBackUp(ResourcePositionDomain resourcePositionConfig, UserRequestContext reqContext) {
        try {
            log.info("开始执行兜底逻辑, posCode={}, identifierId={}", resourcePositionConfig.getCode(), reqContext.getUserIdentifierId());
            // 不需要兜底逻辑
            if (BackupEnum.NOT_BACKUP.equals(BackupEnum.getEnumByCode(resourcePositionConfig.getNeedBackupResource()))
                    || StringUtils.isBlank(resourcePositionConfig.getNeedBackupResource())) {
                log.info("当前资源位无需兜底, posCode={}, identifierId={}", resourcePositionConfig.getCode(), reqContext.getUserIdentifierId());
                QMonitor.recordOne("resource_runtime_backup_no", ImmutableMap.of("posCode", resourcePositionConfig.getCode()));
                return null;
            }
            // 执行兜底逻辑
            QMonitor.recordOne("resource_runtime_need_backup_warn", ImmutableMap.of("posCode", resourcePositionConfig.getCode()));
            ResourceResult resourceResult = renderProcessService.renderForBackUp(resourcePositionConfig);
            ResourceGroupResult resourceGroupResult = new ResourceGroupResult();
            resourceGroupResult.setResources(Lists.newArrayList(resourceResult));
            log.info("当前资源位需要兜底, posCode={}, identifierId={}, 兜底结果={}", resourcePositionConfig.getCode(), reqContext.getUserIdentifierId(), JsonUtils.toJson(resourceResult));
            return resourceGroupResult;
        } catch (Throwable ex) {
            log.error("position_content_backup_execute_error, posCode={}", resourcePositionConfig.getCode(), ex);
            QMonitor.recordOne("resource_runtime_backup_execute_error", ImmutableMap.of("posCode", resourcePositionConfig.getCode()));
            return null;
        }
    }


    /**
     * 获取最终命中的策略结果
     *
     * @param reqContext     请求参数
     * @param resourceConfig 资源位配置
     * @return 策略结果
     */
    private RuleExecuteResult getRuleExecuteResult(UserRequestContext reqContext, ResourcePositionDomain resourceConfig) {
        // 获取当前在线的活动配置
        Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> activityConfigs = activityProcessService.getOnlineActivityConfigs(resourceConfig.getCode(), reqContext);
        if (MapUtils.isEmpty(activityConfigs)) {
            log.info("规则策略活动配置加载为空，用户名={}，设备id={}，资源位code={}", reqContext.getUserName(), reqContext.getDiversionIdentification(), resourceConfig.getCode());
            QMonitor.recordOne("activity_strategy_engine_activity_config_empty", ImmutableMap.of("resourceCode", resourceConfig.getCode()));
            return null;
        }

        // 异步处理每个活动下的策略
        ExecutorService posExecutor = getPosExecutor(resourceConfig.getCode());
        List<CompletableFuture<RuleExecuteResult>> ruleEngineFutures = activityConfigs.entrySet().stream().map(entry -> entry.getValue().stream().map(strategy ->
                CompletableFutureTemplate.orTimeout(CompletableFuture.supplyAsync(() ->
                                        // 执行规则引擎
                                        executeRuleEngine(reqContext, entry.getKey(), strategy, posExecutor)
                                , posExecutor), Duration.ofMillis(posSubmitFutureExecuteTimeoutMill))
                        .exceptionally(timeout -> {
                            QMonitor.recordOne("activity_strategy_engine_executor_timeout", ImmutableMap.of("resourceCode", resourceConfig.getCode()));
                            return null;
                        })).collect(Collectors.toList())).flatMap(Collection::stream).collect(Collectors.toList());

        // 等待所有线程执行完成（过滤逻辑：结果为空、素材失效）
        List<RuleExecuteResult> ruleEngineResults = ruleEngineFutures.stream().filter(Objects::nonNull).map(CompletableFuture::join).filter(Objects::nonNull).filter(this::filterInvalidMaterial).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(ruleEngineResults)) {
            log.info("规则策略执行结果为空，用户名={}，设备id={}，资源位code={}", reqContext.getUserName(), reqContext.getDiversionIdentification(), resourceConfig.getCode());
            QMonitor.recordOne("activity_strategy_engine_execute_empty", ImmutableMap.of("resourceCode", resourceConfig.getCode()));
            return null;
        }
        log.info("规则策略结果排序前，用户名={}，设备id={}，资源位code={}，命中的活动与策略={}", reqContext.getUserName(), reqContext.getDiversionIdentification(), resourceConfig.getCode(), printActivityStrategy(ruleEngineResults));

        // 对活动策略结果排序，获取优先级最高的策略结果（按照优先级）
        RuleExecuteResult ruleExecuteResult = sortStrategyResultByPriority(ruleEngineResults);

        log.info("规则策略结果排序后，用户名={}，设备id={}，资源位code={}，活动code={}，策略id={}", reqContext.getUserName(), reqContext.getDiversionIdentification()
                , resourceConfig.getCode(), ruleExecuteResult.getStrategyConfig().getActivityCode(), ruleExecuteResult.getStrategyConfig().getId());
        QMonitor.recordOne("activity_strategy_engine_execute_success", ImmutableMap.of("resourceCode", resourceConfig.getCode(), "activityCode", ruleExecuteResult.getActivityConfig().getCode()));
        return ruleExecuteResult;
    }


    /**
     * 执行规则引擎
     *
     * @param reqContext
     * @param activityConfig
     * @param strategyConfig
     * @return
     */
    public RuleExecuteResult executeRuleEngine(UserRequestContext reqContext, PromoteActivityHistoryDomain activityConfig, PromoteActivityStrategyHistoryDomain strategyConfig, ExecutorService posExecutor) {
        // 构造规则请求上下文
        RuleContext ruleContext = new RuleContext();
        ruleContext.setReqContext(reqContext);
        ruleContext.setPosExecutor(posExecutor);
        ruleContext.setStrategyConfig(strategyConfig);
        ruleContext.setTraceId(QTracer.currentTraceId());
        ruleContext.setStrategyId(strategyConfig.getId());
        ruleContext.setStrategyPriority(strategyConfig.getPriority());
        ruleContext.setActivityCode(strategyConfig.getActivityCode());
        ruleContext.setActivityPriority(activityConfig.getPriority());
        ruleContext.setResourceCode(activityConfig.getResourceCode());
        ruleContext.setActivityVersion(strategyConfig.getActivityVersion());

        // 执行规则引擎
        if (!ruleEngineService.execute(ruleContext)) {
            return null;
        }

        // 规则执行通过
        return RuleExecuteResult.builder()
                .strategyConfig(strategyConfig)
                .activityConfig(activityConfig)
                .resourceContext(ruleContext.getResourceContext()).build();
    }


    /**
     * 过滤掉失效的素材
     *
     * @param ruleExecuteResult
     * @return
     */
    private boolean filterInvalidMaterial(RuleExecuteResult ruleExecuteResult) {
        String contentConfig = ruleExecuteResult.getStrategyConfig().getContentConfig();

        // 不用进行过滤（因为素材里面没有开启"时间段控制"）
        if (StringUtils.isEmpty(contentConfig) || !contentConfig.contains(SHOW_TIME_CONFIG)) {
            QMonitor.recordOne("filter_invalid_material_normal_material");
            return true;
        }

        List<JSONObject> materials = JsonUtils.fromJson(contentConfig, JsonUtils.buildCollectionType(List.class, JSONObject.class));
        // 过滤不在有效期的素材
        materials = materials.stream().filter(item -> {
            String json = JsonUtils.getJsonByJSON(item, SHOW_TIME_CONFIG);
            TimePeriodContent content = JsonUtils.fromJson(json, TimePeriodContent.class);
            if (content == null || !content.isTimePeriodSwitch()) {
                return true;
            }
            boolean hitDate = content.getDateType().hit(content);
            boolean hitTime = content.getTimeType().hit(content);
            return hitDate && hitTime;
        }).peek(item -> item.remove(SHOW_TIME_CONFIG)).collect(Collectors.toList());

        // 素材未在展示的有限期内
        boolean notEmpty = CollectionUtils.isNotEmpty(materials);
        QMonitor.recordOne("filter_invalid_material_result_" + notEmpty, ImmutableMap.of("resourceCode", ruleExecuteResult.getActivityConfig().getResourceCode()));
        if (!notEmpty) {
            return false;
        }

        // 将过滤后的素材重新塞回去
        ruleExecuteResult.getStrategyConfig().setContentConfig(JsonUtils.toJson(materials));
        return true;
    }


    /**
     * 前置处理
     *
     * @param reqContext
     * @param resourcePositionConfig
     * @throws ServiceException
     */
    private void preProcess(UserRequestContext reqContext, ResourcePositionDomain resourcePositionConfig) throws ServiceException {
        // 前置校验（弹窗、频控...）
        frequencyProcessService.preProcessCheck(reqContext, resourcePositionConfig);
    }


    /**
     * 后置处理
     *
     * @param reqContext
     * @param actionResult
     * @throws ServiceException
     */
    private void postProcess(UserRequestContext reqContext, ActionExecuteResult actionResult, List<ResourceResult<T>> resources) throws ServiceException {
        log.info("资源位请求最终命中策略：用户标识={}，资源位code={}，活动code={}，活动版本={}，策略id={}", reqContext.getUserIdentifierId(), actionResult.getResourceConfig().getCode()
                , actionResult.getActivityConfig().getCode(), actionResult.getActivityConfig().getVersion(), actionResult.getStrategyConfig().getId());

        // 记录pv次数和弹出频次
        frequencyProcessService.recordFrequency(reqContext, actionResult);

        // 处理有多文本展示的情况（一行文本用||截开多个）
        multiTextShow(actionResult.getStrategyConfig(), resources.get(0), reqContext);

        // 填充schema默认值
        populateDefaultValue(actionResult.getStrategyConfig(), resources.get(0));
    }


    /**
     * 对活动策略结果排序，获取优先级最高的策略结果（按照优先级）
     *
     * @param originStrategyResults
     * @return
     */
    private RuleExecuteResult sortStrategyResultByPriority(List<RuleExecuteResult> originStrategyResults) {
        List<RuleExecuteResult> result = originStrategyResults.stream()
                // 先按照活动优先级排序
                .sorted(Comparator.comparingInt((RuleExecuteResult p) -> p.getActivityConfig().getPriority())
                        // 再按照策略优先级排序
                        .thenComparingInt(p -> p.getStrategyConfig().getPriority()))
                .collect(Collectors.toList());
        // 返回优先级最高的策略
        return result.get(0);
    }


    /**
     * 获取资源位配置
     *
     * @param resourcePosCode
     * @return
     * @throws ServiceException
     */
    public ResourcePositionDomain getResourcePositionConfig(String resourcePosCode) throws ServiceException {
        // 优先从缓存获取，缓存未获取到再兜底走DB获取
        ResourcePositionDomain resourcePositionWithBackUp = findResourcePositionWithBackUp(resourcePosCode);
        if (Objects.isNull(resourcePositionWithBackUp)) {
            log.error(String.format("资源位未找到 code: %s", resourcePosCode));
            QMonitor.recordOne("resource_runtime_position_not_found_error");
            throw new ServiceException(ErrorEnum.RESOURCE_NOT_EXIST.getCode(), ErrorEnum.RESOURCE_NOT_EXIST.getMessage());
        }
        return resourcePositionWithBackUp;
    }


    /**
     * 打印命中的活动&策略
     *
     * @param ruleEngineResults
     * @return
     */
    private String printActivityStrategy(List<RuleExecuteResult> ruleEngineResults) {
        return JsonUtils.toJson(ruleEngineResults.stream().map(r ->
                r.getStrategyConfig().getActivityCode() + "[" + r.getStrategyConfig().getActivityVersion() + "]_" + r.getStrategyConfig().getId()).collect(Collectors.toList()));
    }


    /**
     * 获取线程池
     *
     * @param posCode 资源位code
     * @return
     */
    public ExecutorService getGroupPosExecutor(String posCode) {
        String groupPosThreadPoolName = GobrsUtil.getGroupPositionThreadPoolName(posCode);
        return gobrsFacade.getOrCreateResourcePositionThreadPool(groupPosThreadPoolName);
    }


    /**
     * 获取线程池
     *
     * @param posCode 资源位code
     * @return
     */
    public ExecutorService getPosExecutor(String posCode) {
        String groupPosThreadPoolName = GobrsUtil.getPositionThreadPoolName(posCode);
        return gobrsFacade.getOrCreateStrategyThreadPool(groupPosThreadPoolName);
    }


    /**
     * 优先从缓存获取，缓存未获取到再兜底走DB获取
     *
     * @param posCode 资源位code
     * @return
     */
    public ResourcePositionDomain findResourcePositionWithBackUp(String posCode) {
        try {
            // 优先从缓存获取
            ResourcePositionDomain resourcePositionFromCache = findResourcePositionFromCache(posCode);
            if (Objects.isNull(resourcePositionFromCache)) {
                // 从DB获取（兜底）
                log.info("从缓存获取资源配置为空, posCode={}", posCode);
                QMonitor.recordOne("find_resource_position_with_back_up_db");
                resourcePositionFromCache = mybatisManager.selectResourcePositionByCode(posCode);
            }
            return resourcePositionFromCache;
        } catch (Exception e) {
            log.error("获取资源位配置失败, posCode={}", posCode, e);
            QMonitor.recordOne("get_resource_position_domain_error");
            return null;
        }
    }


    /**
     * 从缓存中读取资源位配置
     *
     * @param resourcePosCode 资源位code
     * @return 资源位配置
     */
    public ResourcePositionDomain findResourcePositionFromCache(String resourcePosCode) {
        String cacheKey = "position_" + resourcePosCode;
        return Optional.ofNullable(systemCacheManager.get(cacheKey))
                .map(str -> JsonUtils.fromJson(str, ResourcePositionDomain.class))
                .orElse(null);
    }


    /**
     * 判断资源位组下面的资源位是否都返回
     *
     * @param resources
     * @param posResourceCodes
     * @param targetResourcePosition
     * @param userName
     * @throws ServiceException
     */
    private void checkGroupResult(List<ResourceResult<T>> resources, List<String> posResourceCodes, ResourcePositionDomain targetResourcePosition, String userName) throws ServiceException {
        if (resources.size() != posResourceCodes.size() && !allowedMissingCode(posResourceCodes, resources)) {
            List<String> collect = resources.stream().map(x -> x.getPosCode()).collect(Collectors.toList());
            String missingPosCodes = posResourceCodes.stream().filter(x -> !collect.contains(x)).collect(Collectors.joining(","));
            QMonitor.recordOne("resource_group_one_of_get_null", ImmutableMap.of("posCode", targetResourcePosition.getCode()));
            log.info("resource_group_one_of_get_null missingPosCodes:{}, userName:{}", missingPosCodes, userName);
            throw new ServiceException(ErrorEnum.RESOURCE_GROUP_ONE_OF_GET_NULL.getCode(), "资源位组缺失:" + missingPosCodes);
        }
    }


    /**
     * 新版金刚位允许大促条可以为空
     * 弹框中，浮标可以为空
     *
     * @param posResourceCodes
     * @param resources
     * @return
     */
    private boolean allowedMissingCode(List<String> posResourceCodes, List<ResourceResult<T>> resources) {
        List<String> collect = resources.stream().map(x -> x.getPosCode()).collect(Collectors.toList());
        return posResourceCodes.stream().anyMatch(x -> !collect.contains(x) && ResourcePropertyConfig.allowdMissingCodes.contains(x));
    }


    /**
     * 用双竖线分割成多个文本，循环展示
     */
    private void multiTextShow(PromoteActivityStrategyHistoryDomain strategyConfig, ResourceResult resourceResult, UserRequestContext userRequestContext) {
        String staticType = strategyConfig.getStaticType();
        Schema schema = ResourceModuleConfig.findSchema(staticType);
        if (schema == null) {
            log.error("multiTextShow schema_not_found, staticType:{}", staticType);
            return;
        }
        //获取schema信息，看看里面有没有定义 type=input, mode=multiple的字段，如果有，则做循环处理
        Set<String> multipleInputFields = schema.getFields().stream()
                .filter(x -> MODE_MULTIPLE.equals(x.getMode()) && TYPE_INPUT.equals(x.getType()))
                .map(x -> x.getName())
                .collect(Collectors.toSet());

        List<JSONObject> contentList = resourceResult.getSourceMaterial();
        //redis key, 记录某个uid/openId 记录循环次数
        String loopCountKey = String.format(LOOP_COUNT_KEY, StringUtils.defaultIfEmpty(userRequestContext.getUid(), userRequestContext.getOpenId()), strategyConfig.getId());
        //用来记录实际是否处理过文本
        int dealCount = 0;
        // 每个mode=multiple type=input的字段循环处理
        for (String multipleInputField : multipleInputFields) {
            //字段信息过滤出key=multipleInputField的字段，然后处理。
            List<JSONObject> multipleInputFieldList = contentList.stream().filter(x -> x.containsKey(multipleInputField)).collect(Collectors.toList());
            for (JSONObject jsonObject : multipleInputFieldList) {
                String str = jsonObject.getString(multipleInputField);
                if (StringUtils.isBlank(str)) {
                    continue;
                }
                List<String> stringList = CommonUtils.splitStr(str, DOUBLE_VERTICAL_LINE);
                // 因为是个环形排序，所以循环N次后，又回到原点，所以计算一下需要调用几次
                int n = Integer.parseInt(StringUtils.defaultIfEmpty(redisManager.get(loopCountKey), "0")) % stringList.size();
                //取第n个，放回json里面
                jsonObject.put(multipleInputField, stringList.get(n));
                dealCount++;
            }
        }
        //如果有处理过文本，才记录进redis
        if (dealCount > 0) {
            redisManager.saveCountRedis(loopCountKey, loopCountExpireSeconds);
        }
    }


    /**
     * 如果schema中有默认值字段 且 默认值不为空 且 返回的sourceMaterial的对应字段没有默认值，那么填充默认值
     */
    private void populateDefaultValue(PromoteActivityStrategyHistoryDomain strategyConfig, ResourceResult resourceResult) {
        List<JSONObject> contentList = resourceResult.getSourceMaterial();
        if (CollectionUtils.isEmpty(contentList)) {
            log.error("populateDefaultValue sourceMaterial is empty:{}", JsonUtils.toJson(resourceResult));
            return;
        }
        String staticType = strategyConfig.getStaticType();
        Schema schema = ResourceModuleConfig.findSchema(staticType);
        if (schema == null) {
            log.error("populateDefaultValue schema_not_found, staticType:{}", staticType);
            return;
        }
        //获取schema信息，看看里面有没有定义defaultValue不为空的字段，如果有，则做循环处理
        Map<String, Schema.Field> nameToDefaultValueMap = schema.getFields().stream()
                .filter(x -> StringUtils.isNotBlank(x.getDefaultValue()))
                .collect(Collectors.toMap(Schema.Field::getName, Function.identity()));
        //没有需要填充的默认字段直接返回  或者  没有可以填充的资源
        if (MapUtils.isEmpty(nameToDefaultValueMap)) {
            return;
        }
        // 每个defaultValue不为空的字段循环处理
        for (String fieldName : nameToDefaultValueMap.keySet()) {
            //字段信息过滤出key=defaultValue，然后处理。
            for (JSONObject jsonObject : contentList) {
                String fieldValue = jsonObject.getString(fieldName);
                //如果原始值为空，填充默认值
                if (StringUtils.isBlank(fieldValue)) {
                    String defaultValue = nameToDefaultValueMap.get(fieldName).getDefaultValue();
                    jsonObject.put(fieldName, defaultValue);
                }
            }
        }
    }


}
