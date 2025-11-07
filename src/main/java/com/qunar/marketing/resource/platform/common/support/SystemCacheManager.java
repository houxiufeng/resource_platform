package com.qunar.marketing.resource.platform.common.support;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.ActivityHistoryCacheInfo;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.tc.qmq.Message;
import qunar.tc.qmq.MessageProducer;

import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Component
@Slf4j
public class SystemCacheManager implements ApplicationListener<ApplicationReadyEvent> {

    private Cache<String, String> cache;
    @Resource
    private RedisManager redisManager;
    @Resource
    private MessageProducer producer;
    @Resource
    private ScheduledExecutorService commonScheduledExecutor;
    @Autowired
    private ResourcePositionService resourcePositionService;
    @Autowired
    private ActivityService activityService;
    @Resource(name = "commonExecutor")
    private ExecutorService commonExecutor;

    @Value("${sync.local.cache.subject}")
    private String localCacheSubject;
    @QMapConfig(value = "resource.properties", key = "read_local_cache", defaultValue = "true")
    private static boolean readLocalCache;
    @QMapConfig(value = "resource.properties", key = "write_local_cache", defaultValue = "true")
    private static boolean writeLocalCache;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        this.cache = CacheBuilder.newBuilder()
                //设置缓存容器的初始容量为64, 默认16
                .initialCapacity(128)
                //设置缓存最大容量为1000，超过1000之后就会按照LRU最近虽少使用算法来移除缓存项
                .maximumSize(1000)
                //设置写缓存后n秒钟过期
                .expireAfterWrite(600, TimeUnit.SECONDS)
                .build();

        commonScheduledExecutor.scheduleAtFixedRate(() -> {
            loadPositionInfo();
            loadActivityInfo();
            diffLocalCacheAndRedisCache();
        }, 0, 60, TimeUnit.SECONDS);
    }

    public String set(String key, String value) {
        String data = null;
        try {
            data = redisManager.set(key, value);
        } catch (Exception e) {
            log.error("RedisManager_set_error,key：{}，value：{}", key, value, e);
            QMonitor.recordOne("RedisManager_set_error");
        }

        if (writeLocalCache) {
            CompletableFuture.runAsync(() -> sendToMq(key, value), commonExecutor);
        }
        return data;
    }

    public String get(String key) {
        String value = null;
        try {
            value = redisManager.get(key);
        } catch (Exception e) {
            log.error("RedisManager_get_error,key：{}", key, e);
            QMonitor.recordOne("RedisManager_get_error");
        }
        if (StringUtils.isEmpty(value) && readLocalCache) {
            value = getLocalCache(key);
        }
        return value;
    }

    public void setLocalCache(String key, String value) {
        this.cache.put(key, value);
    }

    public String getLocalCache(String key) {
        return cache.getIfPresent(key);
    }

    public void sendToMq(String key, String value) {
        try {
            Message pm = producer.generateMessage(localCacheSubject);
            pm.setProperty("key", key);
            pm.setProperty("value", value);
            log.info("RedisManager_sendToMq，subject:{}, key：{}，value：{}", localCacheSubject, key, value);
            producer.sendMessage(pm);
        } catch (Exception e) {
            log.error("RedisManager_sendToMq_error,subject:{}, key：{}，value：{}", localCacheSubject, key, value);
            QMonitor.recordOne("RedisManager_sendToMq_error");
        }

    }

    private void loadActivityInfo() {
        log.info("start load activity info");
        try {
            List<PromoteActivityHistoryDomain> availablePromoteActivityHistoryDomains = activityService.getAvailablePromoteActivityHistoryDomains();
            if (CollectionUtils.isEmpty(availablePromoteActivityHistoryDomains)) {
                log.error("no_available_activity_error");
                return;
            }
            //"activityList_" + posCode;
            Map<String, List<PromoteActivityHistoryDomain>> posToActivityMap = availablePromoteActivityHistoryDomains.stream().collect(Collectors.groupingBy(PromoteActivityHistoryDomain::getResourceCode));
            posToActivityMap.forEach((posCode, activityList) -> {
                String activityListKey = activityService.getActivityListStrKey(posCode);
                String activityListValue = activityList.stream().map(x -> activityService.getActivityCacheKey(x.getCode(), x.getVersion())).collect(Collectors.joining(","));
                setLocalCache(activityListKey, activityListValue);
            });

            //"activity_" + activityCode + "_" + activityVersion;
            for (PromoteActivityHistoryDomain availableActivity : availablePromoteActivityHistoryDomains) {
                ActivityHistoryCacheInfo activityHistoryCacheInfo = activityService.buildCheInfoFromDb(availableActivity);
                setLocalCache(activityService.getActivityCacheKey(availableActivity.getCode(), availableActivity.getVersion()), JsonUtils.toJson(activityHistoryCacheInfo));
            }
        } catch (Exception e) {
            log.error("loadActivityInfo_error", e);
            QMonitor.recordOne("load_activity_info_error");
        }

    }

    private void loadPositionInfo() {
        log.info("start load position info");
        try {
            resourcePositionService.selectAllPosition().forEach(resourcePositionDomain -> {
                String positionKey = resourcePositionService.getPosCacheKey(resourcePositionDomain.getCode());
                setLocalCache(positionKey, JsonUtils.toJson(resourcePositionDomain));
            });
        } catch (Exception e) {
            log.error("selectAllPosition_error", e);
            QMonitor.recordOne("select_all_position_error");
        }
    }

    private void diffLocalCacheAndRedisCache() {
        log.info("start diff local cache and redis cache");
        //diff position cache, "position_" + posCode;
        try {
            resourcePositionService.selectAllPosition().forEach(resourcePositionDomain -> {
                String positionKey = resourcePositionService.getPosCacheKey(resourcePositionDomain.getCode());
                String redisValue = redisManager.get(positionKey);
                String localValue = getLocalCache(positionKey);
                if (!Objects.equals(redisValue, localValue)) {
                    log.error("position_local_cache_diff_redis_cache,positionKey:{},redisValue:{},localValue:{}", positionKey, redisValue, localValue);
                    QMonitor.recordOne("position_local_cache_diff_redis_cache");
                }
                QMonitor.recordOne("diff_position_cache_total");
            });
        } catch (Exception e) {
            log.error("diff_position_cache_error", e);
            QMonitor.recordOne("diff_position_cache_error");
        }

        //diff activityList cache, "activityList_" + posCode;
        List<PromoteActivityHistoryDomain> availableActivityHistories = null;
        try {
            availableActivityHistories = activityService.getAvailablePromoteActivityHistoryDomains();
            if (CollectionUtils.isEmpty(availableActivityHistories)) {
                log.error("no_available_activity_for_diff");
                return;
            }
            Map<String, List<PromoteActivityHistoryDomain>> posToActivityMap = availableActivityHistories.stream().collect(Collectors.groupingBy(PromoteActivityHistoryDomain::getResourceCode));
            posToActivityMap.forEach((posCode, activityList) -> {
                String activityListKey = activityService.getActivityListStrKey(posCode);
                String redisValue = Optional.ofNullable(redisManager.get(activityListKey)).orElse("");
                String localValue = Optional.ofNullable(getLocalCache(activityListKey)).orElse("");
                if (!CollectionUtils.isEqualCollection(Arrays.asList(redisValue.split(",")), Arrays.asList(localValue.split(",")))) {
                    log.error("activityList_local_cache_diff_redis_cache,activityListKey:{},redisValue:{},localValue:{}", activityListKey, redisValue, localValue);
                    QMonitor.recordOne("activityList_local_cache_diff_redis_cache");
                }
                QMonitor.recordOne("diff_activityList_cache_total");
            });
        } catch (Exception e) {
            log.error("diff_activityList_error", e);
            QMonitor.recordOne("diff_activityList_error");
        }

        //diff activity version cache, "activity_" + activityCode + "_" + activityVersion;
        try {
            for (PromoteActivityHistoryDomain availableActivity : availableActivityHistories) {
                String activityCacheKey = activityService.getActivityCacheKey(availableActivity.getCode(), availableActivity.getVersion());
                String redisValue = redisManager.get(activityCacheKey);
                String localValue = getLocalCache(activityCacheKey);
                if (!Objects.equals(redisValue, localValue)) {
                    log.error("activity_version_local_cache_diff_redis_cache,activityCacheKey:{},redisValue:{},localValue:{}", activityCacheKey, redisValue, localValue);
                    QMonitor.recordOne("activity_version_local_cache_diff_redis_cache");
                }
                QMonitor.recordOne("diff_activity_version_cache_total");
            }
        } catch (Exception e) {
            log.error("diff_activity_error", e);
            QMonitor.recordOne("diff_activity_error");
        }

    }

}
