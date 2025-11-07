package com.qunar.marketing.resource.platform.api.service;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.common.support.SystemCacheManager;
import com.qunar.marketing.resource.platform.engine.service.RuleEngineService;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.StrategyEngine;
import com.qunar.marketing.resource.platform.position.engine.vo.ActivityHistoryCacheInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.elasticsearch.common.util.set.Sets;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.util.CommonUtils.getWhiteUserKey;
import static com.qunar.marketing.resource.platform.position.service.WhiteUserService.ACTIVITY;
import static com.qunar.marketing.resource.platform.position.service.WhiteUserService.STRATEGY;

/**
 * @Author zichengc.li
 * @Date 2024/11/29 13:00
 * @Description 活动处理
 */
@Slf4j
@Service
public class ActivityProcessService {

    @QMapConfig(value = "resource.properties", key = "needDbBackup", defaultValue = "false")
    private static boolean needDbBackup;

    @QMapConfig(value = "pos_activity_config.properties", key = "resource.activity.db.query.switch", defaultValue = "false")
    private Boolean resourceActivityDbQuerySwitch;

    @Resource
    private RedisManager redisManager;

    @Resource
    private MybatisManager mybatisManager;

    @Resource
    private StrategyEngine strategyEngine;

    @Resource
    private SystemCacheManager systemCacheManager;

    @Resource
    private RuleEngineService ruleEngineService;


    /**
     * 获取当前在线的活动配置
     */
    public Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> getOnlineActivityConfigs(String posCode, UserRequestContext reqContext) {
        // 获取 加白用户的活动配置
        Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> whiteActivityConfigs = getWhiteActivity(posCode, reqContext);
        if (Objects.nonNull(whiteActivityConfigs)) {
            return whiteActivityConfigs;
        }

        // 获取 在线的活动版本列表
        Set<String> activityVersionKeys = getOnlineActivityVersionKeys(posCode);
        if (CollectionUtils.isEmpty(activityVersionKeys)) {
            log.info("当前资源位下的在线活动版本列表为空, posCode={}", posCode);
            QMonitor.recordOne("resource_runtime_position_activities_cache_value_empty", ImmutableMap.of("posCode", posCode));
            return Collections.emptyMap();
        }

        // 获取 在线的活动配置
        Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> availableActivityConfigs = Maps.newHashMap();
        for (String activityVersionKey : activityVersionKeys) {
            // 获取 活动策略配置
            ActivityHistoryCacheInfo activityHistoryCacheInfo = getActivityStrategyInfo(activityVersionKey);
            if (Objects.isNull(activityHistoryCacheInfo)) {
                log.info("活动策略配置获取为空, posCode={}, activityVersionKey={}", posCode, activityVersionKey);
                QMonitor.recordOne("get_activity_cache_info_by_key_empty");
                continue;
            }
            // 校验活动的在线状态（灰度、线上）
            PromoteActivityHistoryDomain activityHistoryDomain = activityHistoryCacheInfo.getActivityHistoryDomain();
            boolean grayCheckStatus = grayCheck(reqContext.getDiversionIdentification(), reqContext.getWhiteListIdentification(), activityHistoryDomain);
            boolean onlineCheckStatus = onlineCheck(activityHistoryDomain);
            if (!grayCheckStatus && !onlineCheckStatus) {
                log.info("当前活动版本被忽略, activityCode={}, version={} ", activityHistoryDomain.getCode(), activityHistoryDomain.getVersion());
                continue;
            }
            // 将在线的活动策略配置 放进map
            log.info("当前活动版本被命中, activityCode={}, version={}, onlineCheckStatus={}, grayCheckStatus={}, identifier={}"
                    , activityHistoryDomain.getCode(), activityHistoryDomain.getVersion(), onlineCheckStatus, grayCheckStatus, reqContext.getUserIdentifierId());
            availableActivityConfigs.put(activityHistoryDomain, activityHistoryCacheInfo.getStrategyHistoryDomains());
        }
        return availableActivityConfigs;
    }


    /**
     * 获取白名单用户的活动配置
     *
     * @param posCode
     * @param reqContext
     * @return
     */
    private Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> getWhiteActivity(String posCode, UserRequestContext reqContext) {
        // 判断是否在白名单中
        String redisKey = getWhiteUserKey(reqContext.getDiversionIdentification());
        if (!redisManager.exists(redisKey)) {
            return null;
        }
        // 缓存的活动策略配置获取为空
        List<String> cacheInfos = redisManager.hmget(redisKey, ACTIVITY, STRATEGY);
        if (CollectionUtils.isEmpty(cacheInfos)) {
            log.error("缓存的活动策略配置获取为空, posCode={}, redisKey={}", redisKey, posCode);
            QMonitor.recordOne("check_white_user_cache_is_null");
            return null;
        }
        // 解析活动配置
        PromoteActivityHistoryDomain activity = JsonUtils.fromJson(cacheInfos.get(0), PromoteActivityHistoryDomain.class);
        if (!activity.getResourceCode().equals(posCode)) {
            log.error("当前请求资源位code与活动缓存资源位code不一致, redisKey={}, reqPosCode={}, curPosCode={}", redisKey, posCode, activity.getResourceCode());
            QMonitor.recordOne("check_white_user_resource_not_hit");
            return null;
        }
        // 解析策略配置
        reqContext.setWhiteUser(true);
        PromoteActivityStrategyHistoryDomain strategy = JsonUtils.fromJson(cacheInfos.get(1), PromoteActivityStrategyHistoryDomain.class);
        // 校验策略是否已加载
        if (!ruleEngineService.existRule(strategy.getId())) {
            log.error("当前缓存策略未存在策略引擎中, activityCode={}, version={}", strategy.getActivityCode(), activity.getVersion());
            return null;
        }
        log.info("白名单活动配置加载成功, activityCode={}, version={}, strategyId={}, redisKey={}", strategy.getActivityCode(), activity.getVersion(), strategy.getId(), redisKey);
        return ImmutableMap.of(activity, Lists.newArrayList(strategy));
    }


    /**
     * 校验活动的线上状态
     *
     * @param activityConfig 活动配置
     * @return
     */
    private static boolean onlineCheck(PromoteActivityHistoryDomain activityConfig) {
        ActivityStatusEnum validStatus = ActivityStatusEnum.getEnumByCode(activityConfig.getStatus());
        if (!ActivityStatusEnum.ONLINE.equals(validStatus)) {
            return false;
        }
        // 活动有效期为空
        if (Objects.isNull(activityConfig.getStartTime()) || Objects.isNull(activityConfig.getEndTime())) {
            QMonitor.recordOne("activity_valid_date_null", ImmutableMap.of("activityCode", activityConfig.getCode()));
            return false;
        }
        // 校验活动配置有效期
        boolean validDate = JodaTimeUtils.isValidDate(new Date(), activityConfig.getStartTime(), activityConfig.getEndTime());
        QMonitor.recordOne("activity_valid_date_check_" + validDate, ImmutableMap.of("activityCode", activityConfig.getCode()));
        if (!validDate) {
            log.info("当前活动未在有效期内, activityCode={}, version={}, startTime={}, endTime={}", activityConfig.getCode(), activityConfig.getVersion(), activityConfig.getStartTime(), activityConfig.getEndTime());
        }
        return validDate;
    }


    /**
     * 校验活动的灰度状态
     *
     * @param identifier       设备标识符
     * @param whiteIdentifiers 设备标识符白名单
     * @param activityConfig   活动配置
     * @return
     */
    private static boolean grayCheck(String identifier, String whiteIdentifiers, PromoteActivityHistoryDomain activityConfig) {
        ActivityStatusEnum validStatus = ActivityStatusEnum.getEnumByCode(activityConfig.getStatus());
        if (!ActivityStatusEnum.GRAY.equals(validStatus)) {
            return false;
        }
        // 灰度白名单判断
        String whiteList = activityConfig.getWhiteList();
        if (StringUtils.isNotBlank(whiteList) && Sets.newHashSet(whiteList.split(",")).contains(whiteIdentifiers)) {
            log.info("当前用户在灰度白名单内, identifier={}, activityCode={}, version={}", whiteIdentifiers, activityConfig.getCode(), activityConfig.getVersion());
            return true;
        }
        if (StringUtils.isBlank(identifier)) {
            QMonitor.recordOne("activity_gray_check_identifier_empty");
            return false;
        }
        // 灰度比例判断
        int curRate = Math.abs(identifier.hashCode() % 100);
        if (curRate >= activityConfig.getGrayRate()) {
            log.info("当前用户不在灰度比例内, identifier={}, activityCode={}, version={}, curRate={}, sysRate={}", identifier, activityConfig.getCode(), activityConfig.getVersion(), curRate, activityConfig.getGrayRate());
            return false;
        }
        QMonitor.recordOne("user_shunt_grayscale_version");
        return true;
    }


    /**
     * 获取 在线的活动版本列表
     *
     * @param posCode 资源位code
     * @return
     */
    public Set<String> getOnlineActivityVersionKeys(String posCode) {
        // 从缓存中获取 在线的活动版本列表
        String onlineActivityVersionKeys = systemCacheManager.get(getActivityListStrKey(posCode));
        if (StringUtils.isNotEmpty(onlineActivityVersionKeys)) {
            return Sets.newHashSet(onlineActivityVersionKeys.split(CommonConstant.SPLIT_COMMA));
        }
        QMonitor.recordOne("resource_runtime_position_available_activities_config_str_cache_miss");
        // DB兜底查询开关
        if (!needDbBackup) {
            return null;
        }
        // 从DB中获取 在线的活动版本列表
        Set<String> onlineActivityVersionKeysFromDb = getOnlineActivityVersionKeysFromDb(posCode);
        log.info("从DB中获取在线的活动版本列表, posCode={}, result={}", posCode, JsonUtils.toJson(onlineActivityVersionKeysFromDb));
        return onlineActivityVersionKeysFromDb;
    }


    /**
     * 获取 活动策略配置
     *
     * @param activityVersionKey
     * @return
     */
    private ActivityHistoryCacheInfo getActivityStrategyInfo(String activityVersionKey) {
        // 从缓存中获取 活动策略配置
        String cacheInfoStr = systemCacheManager.get(activityVersionKey);
        if (StringUtils.isNotBlank(cacheInfoStr)) {
            return JsonUtils.fromJson(cacheInfoStr, ActivityHistoryCacheInfo.class);
        }
        QMonitor.recordOne("resource_runtime_activity_cache_info_miss");
        // DB兜底查询开关
        if (!resourceActivityDbQuerySwitch) {
            return null;
        }
        // 从DB中获取 活动策略配置
        return getActivityStrategyInfoFromDb(activityVersionKey);
    }


    /**
     * 从DB中获取 活动策略配置
     */
    private ActivityHistoryCacheInfo getActivityStrategyInfoFromDb(String activityKey) {
        QMonitor.recordOne("resource_runtime_activity_history_cache_miss");
        String activityCode = getActivityCode(activityKey);
        Integer activityVersion = getActivityVersion(activityKey);
        ActivityHistoryCacheInfo target = buildCheInfoFromDb(activityCode, activityVersion);
        if (Objects.isNull(target)) {
            QMonitor.recordOne("resource_runtime_activity_backup_null_error");
            return null;
        }
        return target;
    }


    /**
     * 从DB中获取 在线的活动版本列表
     *
     * @param posCode 资源位code
     * @return
     */
    private Set<String> getOnlineActivityVersionKeysFromDb(String posCode) {
        // 根据资源位code 查询出 处于在线状态的活动列表
        List<PromoteActivityHistoryDomain> activityConfigs = getOnlineGrayActivityHistories(posCode);
        if (CollectionUtils.isEmpty(activityConfigs)) {
            log.warn("资源位{}数据库无可用活动(在线或者灰度中),资源位:{} ", posCode);
            QMonitor.recordOne("update_resource_availableActivity_db_empty_warn");
            return null;
        }
        // 类型转换：将活动code和version拼接成一个redisKey
        return activityConfigs.stream().map(activity -> getActivityCacheKey(activity.getCode(), activity.getVersion())).collect(Collectors.toSet());
    }


    /**
     * 根据资源位code 查询出 处于在线状态的活动列表
     *
     * @param resourceCode 资源位code
     * @return
     */
    public List<PromoteActivityHistoryDomain> getOnlineGrayActivityHistories(String resourceCode) {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("resourceCode", resourceCode).andIn("status", Lists.newArrayList(ActivityStatusEnum.ONLINE.getCode(), ActivityStatusEnum.GRAY.getCode()));
        example.orderBy("id").desc();
        return mybatisManager.selectActivityHistoryByExample(example);
    }


    private static String getActivityCode(String activityVersionKey) {
        return activityVersionKey.split("_")[1];
    }


    private static Integer getActivityVersion(String activityVersionKey) {
        return Integer.parseInt(activityVersionKey.split("_")[2]);
    }


    public static String getActivityListStrKey(String posCode) {
        return "activityList_" + posCode;
    }


    public static String getActivityCacheKey(String activityCode, Integer activityVersion) {
        return "activity_" + activityCode + "_" + activityVersion;
    }


    private ActivityHistoryCacheInfo buildCheInfoFromDb(String activityCode, Integer version) {
        PromoteActivityHistoryDomain activityHistoryDomain = selectByCode(activityCode, version);
        return buildCheInfoFromDb(activityHistoryDomain);
    }


    private PromoteActivityHistoryDomain selectByCode(String code, Integer version) {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("code", code).andEqualTo("version", version);
        return mybatisManager.selectOneActivityHistoryByExample(example);
    }


    public ActivityHistoryCacheInfo buildCheInfoFromDb(PromoteActivityHistoryDomain promoteActivityHistoryDomain) {
        ActivityHistoryCacheInfo cacheInfo = new ActivityHistoryCacheInfo();
        cacheInfo.setActivityHistoryDomain(promoteActivityHistoryDomain);
        List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains = selectStrategyHistoryListByCodeVersion(promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion());
        cacheInfo.setStrategyHistoryDomains(strategyHistoryDomains);
        return cacheInfo;
    }


    private List<PromoteActivityStrategyHistoryDomain> selectStrategyHistoryListByCodeVersion(String code, Integer version) {
        Example example = new Example(PromoteActivityStrategyHistoryDomain.class);
        example.createCriteria().andEqualTo("activityCode", code).andEqualTo("activityVersion", version);
        return mybatisManager.selectStrategyHistoryByExample(example);
    }


}
