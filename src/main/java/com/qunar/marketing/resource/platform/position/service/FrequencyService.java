package com.qunar.marketing.resource.platform.position.service;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.RedisConstant;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.position.engine.impl.PositionDeliveryProcessorImpl;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.joda.time.DateTime;
import org.joda.time.LocalDate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.MATERIAL_FREQ_MILLS_KEY;

/**
 * @Author zichengc.li
 * @Date 2024/11/8 10:55
 * @Description 弹窗频控处理类
 */
@Slf4j
@Service
public class FrequencyService {

    @Resource
    private RedisManager redisManager;


    /**
     * 判断能否出 新弹窗
     */
    public boolean canNewPop(String userId, Long strategyId, RuleContext ruleContext) {
        // 过滤发券source（只有配置了指定source的策略，才接着往下走）
        List<JSONObject> lists = JsonUtils.fromJson(ruleContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        for (JSONObject materialContent : lists) {
            if (!PositionDeliveryProcessorImpl.resourcePerceptionCouponSources.contains(materialContent.getString("couponCode"))) {
                QMonitor.recordOne("new_pop_frequency_filter_source");
                return false;
            }
        }
        return judge(userId, strategyId, ruleContext.getReqContext());
    }


    /**
     * 判断能否出 新弹窗
     */
    public boolean canNewPop(String userId, Long strategyId, PositionStrategyContext strategyParam) {
        // 过滤发券source（只有配置了指定source的策略，才接着往下走）
        String contentConfig = strategyParam.getConfigInfo().getPromoteActivityStrategyHistoryDomain().getContentConfig();
        List<JSONObject> lists = JsonUtils.fromJson(contentConfig, JsonUtils.buildCollectionType(List.class, JSONObject.class));
        for (JSONObject materialContent : lists) {
            if (!PositionDeliveryProcessorImpl.resourcePerceptionCouponSources.contains(materialContent.getString("couponCode"))) {
                QMonitor.recordOne("new_pop_frequency_filter_source");
                return false;
            }
        }
        return judge(userId, strategyId, strategyParam.getUserRequestContext());
    }


    private boolean judge(String userId, Long strategyId, UserRequestContext userRequestContext) {
        try {
            // 未切换Tab页，直接返回
            if (!userRequestContext.isChooseTab()) {
                QMonitor.recordOne("new_pop_frequency_not_choose_tab");
                return false;
            }

            // 已切换Tab页，且今天已出过新弹窗，直接返回
            String key = String.format(RedisConstant.USER_POP_FREQ_KEY, userId, strategyId);
            if (redisManager.exists(key)) {
                QMonitor.recordOne("new_pop_frequency_already_new");
                return false;
            }

            // 获取原弹窗最近一次的弹窗时间点
            String millsStr = redisManager.lIndex(String.format(MATERIAL_FREQ_MILLS_KEY, userId, strategyId));
            if (StringUtils.isEmpty(millsStr)) {
                QMonitor.recordOne("new_pop_frequency_mills_empty");
                return false;
            }

            // 已切换Tab页，但原弹窗是当天出的，直接返回
            if (isToday(millsStr)) {
                QMonitor.recordOne("new_pop_frequency_already_old");
                return false;
            }

            // 已切换Tab页，当天未出过新弹窗，且原弹窗不是今天出的，允许弹窗
            log.info("此用户允许出新弹窗, userId={}, id={}", userId, strategyId);
            return true;
        } catch (Exception e) {
            log.error("new_pop_frequency_handle_error, userId={}, id={}", userId, strategyId, e);
            QMonitor.recordOne("new_pop_frequency_handle_error");
            return false;
        }
    }


    /**
     * 判断millsStr是否在在当天内
     */
    public boolean isToday(String millsStr) {
        // 获取当前日期的开始时间戳
        LocalDate today = LocalDate.now();
        DateTime startOfDay = today.toDateTimeAtStartOfDay();
        // 获取当前日期的结束时间戳
        DateTime endOfDay = startOfDay.plusDays(1).minusMillis(1);
        // 判断 mills 是否在当天时间范围内
        DateTime dateTime = new DateTime(Long.parseLong(millsStr));
        return dateTime.isAfter(startOfDay) && dateTime.isBefore(endOfDay);
    }


}
