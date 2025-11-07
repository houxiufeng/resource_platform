package com.qunar.marketing.resource.platform.position.engine.impl;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.api.CompletableFutureTemplate;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.RedisConstant;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.invoker.RemoteInvoker;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.config.ResourceModuleConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.engine.PositionDeliveryProcessor;
import com.qunar.marketing.resource.platform.position.engine.StrategyEngine;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.BackupEnum;
import com.qunar.marketing.resource.platform.position.enums.FreqTypeEnum;
import com.qunar.marketing.resource.platform.position.enums.ResourcePopEnum;
import com.qunar.marketing.resource.platform.position.model.Schema;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import com.qunar.marketing.resource.platform.position.render.RenderUtil;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import com.qunar.marketing.resource.platform.utils.GobrsUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.joda.time.DateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.tc.qmq.Message;
import qunar.tc.qmq.MessageProducer;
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
import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.*;
import static com.qunar.marketing.resource.platform.common.util.CommonUtils.getWhiteUserKey;
import static com.qunar.marketing.resource.platform.position.model.Schema.Field.MODE_MULTIPLE;
import static com.qunar.marketing.resource.platform.position.model.Schema.Field.TYPE_INPUT;
import static com.qunar.marketing.resource.platform.position.service.WhiteUserService.ACTIVITY;
import static com.qunar.marketing.resource.platform.position.service.WhiteUserService.STRATEGY;

@Service
@Slf4j
public class PositionDeliveryProcessorImpl<T extends ContentCommonConfigVo> implements PositionDeliveryProcessor {

    private static final Logger POSITION_EXPOSURE = LoggerFactory.getLogger("position_exposure");

    @QMapConfig(value = "pos_activity_config.properties", key = "pos_submit_future_execute_timeout_mill", defaultValue = "1000")
    private Long posSubmitFutureExecuteTimeoutMill = 1000L;

    @QMapConfig(value = "pos_activity_config.properties", key = "pv_close_time", defaultValue = "3600")
    private Integer pvCloseTime;

    @QMapConfig(value = "pos_activity_config.properties", key = "need_filter_fish_sources", defaultValue = "wechathome")
    public static List<String> filterFishSources;

    @QMapConfig(value = "pos_activity_config.properties", key = "activity_resource_perception_coupon_sources", defaultValue = "resourcePerception")
    public static Set<String> resourcePerceptionCouponSources;

    @QMapConfig(value = "pos_activity_config.properties", key = "app_si_da_jin_gang_resource_code", defaultValue = "yaoKaLeftOne,yaoKaLeftTwo,yaoKaRightOne,yaoKaRightTwo")
    public Set<String> appSiDaJinGangResourceCode;

    @QMapConfig(value = "materialDashboard.properties", key = "material_dashboard_resource_code_white_list", defaultValue = "yaoKaLeftOne,yaoKaLeftTwo,yaoKaRightOne,yaoKaRightTwo")
    public Set<String> materialDashboardResourceCodeWhiteList;

    @QMapConfig(value = "materialDashboard.properties", key = "material_dashboard_send_switch", defaultValue = "false")
    public static boolean materialDashboardSendSwitch;

    @Value("${resource.platform.material.dashboard}")
    private String subject;

    @Autowired
    private ActivityService activityService;

    @Autowired
    private StrategyEngine strategyEngine;

    @Resource
    private RedisManager redisManager;

    @Autowired
    private GobrsFacade gobrsFacade;

    @Resource(name = "positionLogExecutor")
    private ExecutorService positionLogExecutor;

    @Resource(name = "materialDashboardExecutor")
    private ExecutorService materialDashboardExecutor;

    @Resource
    private ResourcePositionService resourcePositionService;

    @Resource
    private MessageProducer producer;
    @Resource
    private RemoteInvoker remoteInvoker;
    @Resource(name = "commonExecutor")
    private ExecutorService commonExecutor;

    @Override
    public ResourceGroupResult<T> processClientDeliveryRequest(UserRequestContext userRequestContext, ResourcePositionDomain targetResourcePosition) {
        //并行运行策略引擎
        try {
            PositionStrategyContext.ResultInfo resultInfo = getFinalBizResultByEngine(targetResourcePosition, userRequestContext);
            if (resultInfo != null) {
                PromoteActivityStrategyHistoryDomain strategyHistoryDomain = resultInfo.getFinalStrategyHistoryDomain();
                QMonitor.recordOne("resource_runtime_execute_render_normal", ImmutableMap.of("posCode", targetResourcePosition.getCode(), "activityCode", resultInfo.getFinalStrategyHistoryDomain().getActivityCode()));
                ResourceResult resourceResult = RenderUtil.render(strategyHistoryDomain.getStaticType(), strategyHistoryDomain.getContentConfig(), targetResourcePosition, userRequestContext, resultInfo);
                resourceResult.setRotationInterval(strategyHistoryDomain.getRotationInterval());
                resourceResult.setGroupBackUpImage(strategyHistoryDomain.getGroupBackUpImage());
                resourceResult.setJumpType(strategyHistoryDomain.getJumpType());
                resourceResult.setJumpUrl(strategyHistoryDomain.getJumpUrl());
                resourceResult.setActivityCode(strategyHistoryDomain.getActivityCode());
                resourceResult.setPosCode(targetResourcePosition.getCode());
                resourceResult.setCouponData(resultInfo.getCouponData());
                ResourceGroupResult resourceGroupResult = new ResourceGroupResult();
                resourceGroupResult.setResources(Lists.newArrayList(resourceResult));
                //后置处理
                postProcess(userRequestContext, targetResourcePosition, resourceResult, resultInfo);
                return resourceGroupResult;
            }
        } catch (Throwable ex) {
            QMonitor.recordOne("resource_runtime_strategies_execute_error", ImmutableMap.of("posCode", targetResourcePosition.getCode()));
            log.error("resource_runtime_strategies_execute_error:{} , ex: {}", targetResourcePosition.getCode(), ex);
        }
        //正常逻辑执行兜底策略
        log.info("未命中任何策略组，开始执行执行兜底逻辑 resourcePositionCode:{}", targetResourcePosition.getCode());
        return executeBackUp(targetResourcePosition, userRequestContext);
    }

    public ResourceGroupResult<T> executeBackUp(ResourcePositionDomain targetResourcePosition, UserRequestContext userRequestContext) {
        try {
            if (BackupEnum.NEED_BACKUP == BackupEnum.getEnumByCode(targetResourcePosition.getNeedBackupResource())) {
                //执行兜底逻辑
                QMonitor.recordOne("resource_runtime_need_backup_warn", ImmutableMap.of("posCode", targetResourcePosition.getCode()));
                log.info("当前资源位{}需要兜底", targetResourcePosition.getCode());
                String backupContentType = targetResourcePosition.getBackupContentType();
                ResourceResult resourceResult = RenderUtil.renderForBackUp(backupContentType, targetResourcePosition.getBackupConfigContent(), targetResourcePosition, userRequestContext);
                resourceResult.setPosCode(targetResourcePosition.getCode());
                resourceResult.setBackUp(true);
                // 轮播间隔添加默认值
                resourceResult.setRotationInterval(5000);
                // TODO 兜底的背景图如何处理？
                ResourceGroupResult resourceGroupResult = new ResourceGroupResult();
                resourceGroupResult.setResources(Lists.newArrayList(resourceResult));
                log.info("当前资源位{}需要兜底，兜底结果为:{}", targetResourcePosition.getCode(), JsonUtils.toJson(resourceResult));
                // 日志收集
                recordLog(targetResourcePosition.getCode(), StringUtils.EMPTY, userRequestContext, resourceResult, null);
                return resourceGroupResult;
            } else {
                log.info("当前资源位{}无需兜底", targetResourcePosition.getCode());
                QMonitor.recordOne("resource_runtime_backup_no", ImmutableMap.of("posCode", targetResourcePosition.getCode()));
            }
        } catch (Throwable ex) {
            QMonitor.recordOne("resource_runtime_backup_execute_error", ImmutableMap.of("posCode", targetResourcePosition.getCode()));
            log.error("position_content_backup_execute__error:{} , ex: {}", targetResourcePosition.getCode(), ex);
        }
        return null;
    }


    private PositionStrategyContext.ResultInfo getFinalBizResultByEngine(ResourcePositionDomain availableResourcePosition, UserRequestContext userRequestContext) throws ServiceException {
        //得到可使用的活动信息
        Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> activityHistoryCacheInfos = handleWhite(availableResourcePosition, userRequestContext);
        if (activityHistoryCacheInfos == null) {
            activityHistoryCacheInfos = activityService.getRuntimeAvailableActivityDomains(availableResourcePosition.getCode(), userRequestContext.getDiversionIdentification(), userRequestContext.getWhiteListIdentification());
        }
        //运行策略
        List<CompletableFuture<PositionStrategyContext.ResultInfo>> activityFutures = new ArrayList<>(activityHistoryCacheInfos.size());
        activityHistoryCacheInfos.forEach((key, value) -> activityFutures.addAll(value.stream().map(
                strategyHistoryDomain -> determineActivityStrategyByEngine(key, strategyHistoryDomain, userRequestContext)
        ).collect(Collectors.toList())));

        // 等待所有任务
        List<PositionStrategyContext.ResultInfo> filteredResult = activityFutures.stream().filter(Objects::nonNull).map(CompletableFuture::join).filter(Objects::nonNull).collect(Collectors.toList());

        //排序
        return decideStrategyResult(filteredResult);
    }

    private Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> handleWhite(ResourcePositionDomain availableResourcePosition, UserRequestContext userRequestContext) {
        // 是否命中白名单
        String userSeq = userRequestContext.getDiversionIdentification();
        String redisKey = getWhiteUserKey(userSeq);
        if (!redisManager.exists(redisKey)) {
            return null;
        }
        // 缓存是否为空
        List<String> cacheInfos = redisManager.hmget(redisKey, ACTIVITY, STRATEGY);
        if (CollectionUtils.isEmpty(cacheInfos)) {
            log.error("check_white_user_cache_is_null, userSeq:{}", userSeq);
            QMonitor.recordOne("check_white_user_cache_is_null");
            return null;
        }
        // 匹配资源位code
        PromoteActivityHistoryDomain activity = JsonUtils.fromJson(cacheInfos.get(0), PromoteActivityHistoryDomain.class);
        if (!activity.getResourceCode().equals(availableResourcePosition.getCode())) {
            log.error("check_white_user_resource_not_hit, userSeq:{}, cacheCode:{}, targetCode:{}", userSeq, activity.getResourceCode(), availableResourcePosition.getCode());
            QMonitor.recordOne("check_white_user_resource_not_hit");
            return null;
        }
        // 构建白名单缓存
        userRequestContext.setWhiteUser(true);
        PromoteActivityStrategyHistoryDomain strategy = JsonUtils.fromJson(cacheInfos.get(1), PromoteActivityStrategyHistoryDomain.class);
        // 校验草稿是否上线
        if (!strategyEngine.checkStrategyRuleExist(strategy)) {
            log.error("check_white_user_strategy_check_failed, activityCode:{}, version:{}, redisKey={}", strategy.getActivityCode(), activity.getVersion(), redisKey);
            return null;
        }
        log.info("white_user_check_success, activityCode={}, version={}, strategyId={}, redisKey={}", strategy.getActivityCode(), activity.getVersion(), strategy.getId(), redisKey);
        return ImmutableMap.of(activity, Lists.newArrayList(strategy));
    }

    /**
     * 记录pv次数和弹出频次
     *
     * @param userRequestContext        用户信息
     * @param availableResourcePosition 资源位信息
     */
    private void recordFrequency(UserRequestContext userRequestContext, ResourcePositionDomain availableResourcePosition, PositionStrategyContext.ResultInfo result) throws ServiceException {
        // 登录弹窗频次
        Boolean isLoginPop = result.getIsLoginPop();
        String pvTag = userRequestContext.getPvTag();
        String userId = userRequestContext.getDiversionIdentification();
        if (isLoginPop != null && isLoginPop) {
            handlePopUpFreq(userId, pvTag);
        }
        // 素材弹出频次
        PositionStrategyContext.FreqInfo freqInfo = result.getFreqInfo();
        if (freqInfo != null) {
            // 获取频控配置
            Integer materialFreqDay = freqInfo.getMaterialFreqDay();
            Integer materialFreqTimes = freqInfo.getMaterialFreqTimes();
            int expire = materialFreqDay * 24 * 3600;
            // 记录频控次数
            Long id = result.getFinalStrategyHistoryDomain().getId();
            String materialFreqLimitKey = String.format(MATERIAL_FREQ_LIMIT_KEY, userId, id);

            // 记录原弹窗pv
            if (FreqTypeEnum.ORIGINAL_POP.equals(freqInfo.getFreqType())) {
                QMonitor.recordOne("cache_record_original_pop_uv");
                saveCountRedis(materialFreqLimitKey, expire);
                // 记录频控阈值
                String materialThresholdKey = String.format(MATERIAL_THRESHOLD_KEY, userId, id);
                redisManager.setex(materialThresholdKey, expire, materialFreqTimes.toString());
                // 记录原弹窗的时间点
                String freqMillsKey = String.format(MATERIAL_FREQ_MILLS_KEY, userId, id);
                lPushEx(freqMillsKey, String.valueOf(System.currentTimeMillis()), expire);
            }

            // 记录新弹窗pv
            if (FreqTypeEnum.NEW_USER_POP.equals(freqInfo.getFreqType())) {
                QMonitor.recordOne("cache_record_new_user_pop_uv");
                String popKey = String.format(RedisConstant.USER_POP_FREQ_KEY, userId, id);
                // 当天过期
                int expireSec = getCurDawnGapSec();
                saveCountRedis(popKey, expireSec);
            }
        }
        // 记录远程弹框控制记录
        if (result.getRemotePopControl() != null) {
            CompletableFuture.runAsync(() -> remoteInvoker.freqRecordpop(result.getRemotePopControl().getUserName(), result.getRemotePopControl().getPage(), result.getRemotePopControl().getPop()), commonExecutor);
        }
        // 资源位是否为弹窗
        String type = availableResourcePosition.getType();
        ResourcePopEnum enumByCode = ResourcePopEnum.getEnumByCode(type);
        if (ResourcePopEnum.POP_RESOURCE.equals(enumByCode)) {
            // 获取配置信息
            Integer day = availableResourcePosition.getDay();
            String code = availableResourcePosition.getCode();
            // 添加pv次数
            String pvKey = String.format(PV_LIMIT_KEY, code, userId, pvTag);
            saveCountRedis(pvKey, pvCloseTime);
            // 资源位弹出频次
            String resourceFreqKey = String.format(RESOURCE_FREQ_LIMIT_KEY, code, userId);
            saveCountRedis(resourceFreqKey, day * 24 * 3600);
        }
    }

    /**
     * 处理弹窗频次
     *
     * @param userId 用户id
     * @param pvTag  pv标签
     * @throws ServiceException 异常
     */
    private void handlePopUpFreq(String userId, String pvTag) throws ServiceException {
        String popUpKey = String.format(POPUP_FREQ_LIMIT_KEY, userId, pvTag);
        if (redisManager.exists(popUpKey)) {
            log.info("popup_pv_exceed_limit, userId:{}", userId);
            QMonitor.recordOne("popup_pv_exceed_limit");
            throw new ServiceException(ErrorEnum.POPUP_PV_EXCEED_LIMIT.getCode(), ErrorEnum.POPUP_PV_EXCEED_LIMIT.getMessage());
        }
        saveCountRedis(popUpKey, pvCloseTime);
    }

    /**
     * 保存次数到redis
     *
     * @param key    key
     * @param expire 过期时间
     */
    private void saveCountRedis(String key, int expire) {
        if (redisManager.exists(key)) {
            redisManager.incr(key);
            return;
        }
        redisManager.incr(key);
        redisManager.expire(key, expire);
    }

    private void doSort(PositionStrategyContext.ResultInfo result, List<JSONObject> contentList) {
        if (CollectionUtils.isEmpty(result.getSortInfos())) {
            return;
        }
        Set<String> sortElements = contentList.stream().map(x -> x.getString(MATERIAL_NAME)).collect(Collectors.toSet());
        for (PositionStrategyContext.SortInfo sortInfo : result.getSortInfos()) {
            sortInfo.getResourceSort().sort(contentList, sortElements, sortInfo);
        }
    }

    private void postProcess(UserRequestContext userRequestContext, ResourcePositionDomain targetResourcePosition, ResourceResult resourceResult, PositionStrategyContext.ResultInfo result) throws ServiceException {
        PromoteActivityStrategyHistoryDomain strategyHistoryDomain = result.getFinalStrategyHistoryDomain();
        log.info("[最终命中策略组]资源位:{},活动code:{},版本:{},策略ID:{}", result.getFinalActivityHistoryDomain().getResourceCode(), strategyHistoryDomain.getActivityCode(),
                strategyHistoryDomain.getActivityVersion(), strategyHistoryDomain.getId());

        // 记录pv次数和弹出频次
        recordFrequency(userRequestContext, targetResourcePosition, result);
        //排序
        doSort(result, resourceResult.getSourceMaterial());

        //处理有多文本展示的情况（一行文本用||截开多个）
        multiTextShow(result, resourceResult, userRequestContext);
        //填充schema默认值
        populateDefaultValue(result, resourceResult, userRequestContext);
        // 日志收集
        recordLog(targetResourcePosition.getCode(), strategyHistoryDomain.getActivityCode(), userRequestContext, resourceResult, result);
        // 素材看板信息 发送MQ
        if (materialDashboardSendSwitch) {
            sendMq(targetResourcePosition.getCode(), targetResourcePosition.getName(), result, userRequestContext.getUid(), userRequestContext.getUserName());
        }
    }

    /**
     * 如果schema中有默认值字段 且 默认值不为空 且 返回的sourceMaterial的对应字段没有默认值，那么填充默认值
     */
    private void populateDefaultValue(PositionStrategyContext.ResultInfo result, ResourceResult resourceResult, UserRequestContext userRequestContext) {
        List<JSONObject> contentList = resourceResult.getSourceMaterial();
        if (CollectionUtils.isEmpty(contentList)) {
            log.error("populateDefaultValue sourceMaterial is empty:{}", JsonUtils.toJson(resourceResult));
            return;
        }
        String staticType = result.getFinalStrategyHistoryDomain().getStaticType();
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


    /**
     * 将数据保存至 redis list
     */
    private void lPushEx(String key, String value, int expire) {
        if (redisManager.exists(key)) {
            redisManager.lPush(key, value);
            return;
        }
        redisManager.lPush(key, value);
        redisManager.expire(key, expire);
    }


    /**
     * 获取当前时刻 距离今晚24点，还有多少秒
     *
     * @return 秒
     */
    public int getCurDawnGapSec() {
        DateTime now = DateTime.now();
        DateTime midnight = now.withTimeAtStartOfDay().plusDays(1);
        org.joda.time.Duration duration = new org.joda.time.Duration(now, midnight);
        return (int) duration.getStandardSeconds();
    }


    private PositionStrategyContext.ResultInfo decideStrategyResult(List<PositionStrategyContext.ResultInfo> originStrategyResults) {
        if (CollectionUtils.isEmpty(originStrategyResults) || originStrategyResults.stream().allMatch(x -> x.getFinalStrategyHistoryDomain() == null)) {
            return null;
        }
        log.info("原始结果:{}", JsonUtils.toJson(originStrategyResults));
        // 按照活动优先级排序
        List<PositionStrategyContext.ResultInfo> collect = originStrategyResults.stream()
                .filter((resultInfo -> resultInfo.getFinalStrategyHistoryDomain() != null))
                .sorted(Comparator.comparingInt(p -> p.getFinalActivityHistoryDomain().getPriority()))
                .collect(Collectors.toList());

        if (CollectionUtils.isEmpty(collect)) {
            return null;
        }
        // 按照策略优先级排序
        List<PositionStrategyContext.ResultInfo> result = collect.stream()
                .filter(s -> s.getFinalActivityHistoryDomain().getPriority().equals(collect.get(0).getFinalActivityHistoryDomain().getPriority()))
                .sorted(Comparator.comparingInt(p -> p.getFinalStrategyHistoryDomain().getPriority()))
                .collect(Collectors.toList());

        return result.get(0);
    }

    private CompletableFuture<PositionStrategyContext.ResultInfo> determineActivityStrategyByEngine(PromoteActivityHistoryDomain activityHistoryDomain, PromoteActivityStrategyHistoryDomain strategyHistoryDomain, UserRequestContext userRequestContext) {
        try {
            //1、校验规则是否OK
            if (!strategyEngine.checkStrategyRuleExist(strategyHistoryDomain)) {
                QMonitor.recordOne("resource_runtime_engine_check_error", ImmutableMap.of("activityCode", activityHistoryDomain.getCode(), "version", activityHistoryDomain.getVersion() + ""));
                log.error("策略引擎前置校验失败 posCode:{} activityCode:{} version:{}", activityHistoryDomain.getResourceCode(), activityHistoryDomain.getCode(), activityHistoryDomain.getVersion());
                return null;
            }
            //2、准备执行上下文
            PositionStrategyContext context = new PositionStrategyContext();
            context.setUserRequestContext(userRequestContext);
            context.setTraceId(QTracer.currentTraceId());

            context.getConfigInfo().setPromoteActivityHistoryDomain(activityHistoryDomain);
            context.getConfigInfo().setPromoteActivityStrategyHistoryDomain(strategyHistoryDomain);

            PromoteActivityStrategyHistoryDomain originActivityStrategy = new PromoteActivityStrategyHistoryDomain();
            BeanUtils.copyProperties(strategyHistoryDomain,originActivityStrategy);
            context.getConfigInfo().setOriginActivityStrategy(originActivityStrategy);

            context.getConfigInfo().setTaskConfig(GobrsFacadeImpl.getActivityVersionStrategyBeanConditionConfigs(String.valueOf(strategyHistoryDomain.getId()), 0));

            String finalRuleName = "rule_strategy_" + strategyHistoryDomain.getId();
            context.setRuleName(finalRuleName);//得到独立线程池 trace
            String resourcePositionThreadPoolName = GobrsUtil.getPositionThreadPoolName(activityHistoryDomain.getResourceCode());

            ExecutorService threadPool = gobrsFacade.getOrCreateStrategyThreadPool(resourcePositionThreadPoolName);
            //提交线程池
            return CompletableFutureTemplate.orTimeout(CompletableFuture.supplyAsync(() -> strategyEngine.execute(finalRuleName, context), threadPool), Duration.ofMillis(posSubmitFutureExecuteTimeoutMill));
        } catch (Throwable ex) {
            QMonitor.recordOne("resource_runtime_strategy_submit_error", ImmutableMap.of("posCode", activityHistoryDomain.getResourceCode()));
            log.error("submitStrategy执行报错 resourceCode:" + activityHistoryDomain.getResourceCode() + " activityCode:" + activityHistoryDomain.getCode(), ex);
        }
        return null;
    }


    private void recordLog(String resourceCode, String activityCode, UserRequestContext userRequestContext, ResourceResult resourceResult, PositionStrategyContext.ResultInfo resultInfo) {
        try {
            CompletableFuture.runAsync(() -> {
                if (!appSiDaJinGangResourceCode.contains(resourceCode)) {
                    return;
                }

                Pair<String, String> uidAndTimeStamp = resourcePositionService.getUidAndTimeStamp(userRequestContext.getCParam());
                if (Objects.isNull(uidAndTimeStamp)) {
                    return;
                }
                // 日志打印并收集
                Map<String, String> logMap = Maps.newHashMap();
                logMap.put("uid", uidAndTimeStamp.getLeft());
                logMap.put("resourceCode", resourceCode);
                logMap.put("activityCode", activityCode);
                logMap.put("timestamp", uidAndTimeStamp.getRight());
                logMap.put("userName", StringUtils.defaultString(userRequestContext.getUserName()));
                logMap.put("exposureMaterial", JsonUtils.toJson(resourceResult.getSourceMaterial()));
                logMap.put("intentionBiz", Objects.nonNull(resultInfo) ? resultInfo.getIntentionBiz() : StringUtils.EMPTY);
                logMap.put("belongBiz", Objects.nonNull(resultInfo) ? resultInfo.getBelongBiz() : StringUtils.EMPTY);
                logMap.put("strategy", Objects.nonNull(resultInfo) ? resultInfo.getStrategy() : StringUtils.EMPTY);
                logMap.put("identity", Objects.nonNull(resultInfo) ? JsonUtils.toJson(resultInfo.getIdentityEnums()) : StringUtils.EMPTY);
                POSITION_EXPOSURE.info(JsonUtils.toJson(logMap));
            }, positionLogExecutor);
        } catch (Exception e) {
            log.error("position_exposure_log_error, activityCode={}, userRequestContext={}", activityCode, JsonUtils.toJson(userRequestContext), e);
            QMonitor.recordOne("position_exposure_log_error");
        }
    }

    private void sendMq(String resourceCode, String resourceName, PositionStrategyContext.ResultInfo resultInfo, String uid, String un) {
        try {
            //过滤app腰卡资源位
            if (!materialDashboardResourceCodeWhiteList.contains(resourceCode)) {
                return;
            }
            CompletableFuture.runAsync(() -> {
                Map<String, Object> map = Maps.newHashMap();
                map.put("resourceName", resourceName);
                map.put("resultInfo", resultInfo);
                map.put("uid", uid);
                // 创建消息
                Message message = producer.generateMessage(subject);
                // 保存业务数据到消息中
                message.setProperty("materialDashboard", JsonUtils.toJson(map));
                // 发送消息
                producer.sendMessage(message);
                QMonitor.recordOne("material_dashboard_send_mq");
            }, materialDashboardExecutor);
        } catch (Exception e) {
            log.error("position_material_send_mq_error,resourceCode={},uid={},un={}", resourceCode, uid, un, e);
            QMonitor.recordOne("position_material_send_mq_error");
        }
    }

    //用双竖线分割成多个文本，循环展示
    private void multiTextShow(PositionStrategyContext.ResultInfo result, ResourceResult resourceResult, UserRequestContext userRequestContext) {
        String staticType = result.getFinalStrategyHistoryDomain().getStaticType();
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
        String loopCountKey = String.format(LOOP_COUNT_KEY, StringUtils.defaultIfEmpty(userRequestContext.getUid(), userRequestContext.getOpenId()), result.getFinalStrategyHistoryDomain().getId());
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

}
