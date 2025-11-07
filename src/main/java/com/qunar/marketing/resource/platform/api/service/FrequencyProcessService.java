package com.qunar.marketing.resource.platform.api.service;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.engine.model.ActionExecuteResult;
import com.qunar.marketing.resource.platform.common.constants.RedisConstant;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.invoker.RemoteInvoker;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.FreqTypeEnum;
import com.qunar.marketing.resource.platform.position.enums.ResourcePopEnum;
import lombok.extern.slf4j.Slf4j;
import org.joda.time.DateTime;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.*;
import static com.qunar.marketing.resource.platform.common.util.CommonUtils.getWhiteUserKey;

/**
 * @Author zichengc.li
 * @Date 2024/11/29 15:14
 * @Description 频控弹窗处理
 */
@Slf4j
@Service
public class FrequencyProcessService {

    @QMapConfig(value = "pos_activity_config.properties", key = "pv_close_time", defaultValue = "3600")
    private Integer pvCloseTime;

    @Resource
    private RedisManager redisManager;

    @Resource
    private RemoteInvoker remoteInvoker;

    @Resource(name = "commonExecutor")
    private ExecutorService commonExecutor;


    /**
     * 前置校验
     *
     * @param userRequestContext     用户信息
     * @param targetResourcePosition 资源位信息
     * @throws ServiceException 业务异常
     */
    public void preProcessCheck(UserRequestContext userRequestContext, ResourcePositionDomain targetResourcePosition) throws ServiceException {
        // 是否为弹窗资源位
        String type = targetResourcePosition.getType();
        ResourcePopEnum enumByCode = ResourcePopEnum.getEnumByCode(type);
        if (!ResourcePopEnum.POP_RESOURCE.equals(enumByCode)) {
            return;
        }
        // 白名单跳过频控
        String userSeq = userRequestContext.getDiversionIdentification();
        String redisKey = getWhiteUserKey(userSeq);
        if (redisManager.exists(redisKey)) {
            return;
        }
        // 判断PV的次数
        String pvTag = userRequestContext.getPvTag();
        String posCode = targetResourcePosition.getCode();
        Integer pvCount = targetResourcePosition.getPvCount();
        String userId = userRequestContext.getDiversionIdentification();
        String pvKey = String.format(PV_LIMIT_KEY, posCode, userId, pvTag);
        if (pvCount != null && pvCount != 0 && redisManager.exists(pvKey) && Integer.parseInt(redisManager.get(pvKey)) >= pvCount) {
            log.info("pv_count_exceed_limit, userId:{}", userId);
            QMonitor.recordOne("pv_count_exceed_limit");
            throw new ServiceException(ErrorEnum.PV_COUNT_EXCEED_LIMIT.getCode(), ErrorEnum.PV_COUNT_EXCEED_LIMIT.getMessage());
        }
        // 判断频次的次数
        Integer count = targetResourcePosition.getCount();
        String freqKey = String.format(RESOURCE_FREQ_LIMIT_KEY, posCode, userId);
        if (count != null && count != 0 && redisManager.exists(freqKey) && Integer.parseInt(redisManager.get(freqKey)) >= count) {
            log.info("freq_count_exceed_limit, userId:{}", userId);
            QMonitor.recordOne("freq_count_exceed_limit");
            throw new ServiceException(ErrorEnum.FREQUENCY_COUNT_EXCEED_LIMIT.getCode(), ErrorEnum.FREQUENCY_COUNT_EXCEED_LIMIT.getMessage());
        }
    }


    /**
     * 记录pv次数和弹出频次
     *
     * @param userRequestContext 用户信息
     * @param actionResult       行为结果
     */
    public void recordFrequency(UserRequestContext userRequestContext, ActionExecuteResult actionResult) throws ServiceException {
        // 处理弹窗策略（LoginPopStrategy）
        if (Objects.nonNull(actionResult.getResourceContext().getIsLoginPop()) && actionResult.getResourceContext().getIsLoginPop()) {
            handlePopUpFreq(userRequestContext.getDiversionIdentification(), userRequestContext.getPvTag());
        }
        // 处理频控策略（FrequencyStrategy）
        if (Objects.nonNull(actionResult.getResourceContext().getFreqInfo())) {
            handleFrequencyStrategy(userRequestContext.getDiversionIdentification(), actionResult);
        }
        // 处理远程控制弹框策略（RemotePopControlService）
        if (Objects.nonNull(actionResult.getResourceContext().getRemotePopControl())) {
            CompletableFuture.runAsync(() -> remoteInvoker.freqRecordpop(actionResult.getResourceContext().getRemotePopControl().getUserName()
                    , actionResult.getResourceContext().getRemotePopControl().getPage(), actionResult.getResourceContext().getRemotePopControl().getPop()), commonExecutor);
        }
        // 处理弹窗资源位
        ResourcePopEnum enumByCode = ResourcePopEnum.getEnumByCode(actionResult.getResourceConfig().getType());
        if (ResourcePopEnum.POP_RESOURCE.equals(enumByCode)) {
            handlePopResource(userRequestContext.getDiversionIdentification(), userRequestContext.getPvTag(), actionResult.getResourceConfig());
        }
    }


    /**
     * 处理频控策略（FrequencyStrategy）
     *
     * @param userId
     * @param actionResult
     */
    private void handleFrequencyStrategy(String userId, ActionExecuteResult actionResult) {
        // 获取频控配置
        PositionStrategyContext.FreqInfo freqInfo = actionResult.getResourceContext().getFreqInfo();
        Integer materialFreqDay = freqInfo.getMaterialFreqDay();
        Integer materialFreqTimes = freqInfo.getMaterialFreqTimes();
        int expire = materialFreqDay * 24 * 3600;
        // 记录频控次数
        Long id = actionResult.getStrategyConfig().getId();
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


    /**
     * 处理弹窗资源位
     *
     * @param userId
     * @param pvTag
     * @param availableResourcePosition
     */
    private void handlePopResource(String userId, String pvTag, ResourcePositionDomain availableResourcePosition) {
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


    /**
     * 处理弹窗策略（LoginPopStrategy）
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


}
