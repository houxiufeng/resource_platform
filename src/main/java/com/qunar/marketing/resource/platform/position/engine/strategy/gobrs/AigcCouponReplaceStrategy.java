package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gobrs.async.core.anno.Task;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.market.util.MD5Utils;
import com.qunar.marketing.resource.platform.api.invoker.CouponAmountDqInvoker;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.invoker.AigcInvoker;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.dto.ContentConfigDTO;
import com.qunar.marketing.resource.platform.position.model.dto.CouponAmountResponse;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.math.RoundingMode;
import java.util.*;

/**
 * @Author zichengc.li
 * @Date 2024/2/28 14:52
 * @Description aigc素材动态替换
 */
@Slf4j
@Task(value = "aigcReplace")
@StrategyInfo(name = "aigc代金券替换", code = "aigcReplace", desc = "aigc代金券替换")
public class AigcCouponReplaceStrategy extends AbstractPositionStrategy {

    public static final String REPLACE_MARK = "$$#####$$";

    public static final String REPLACE_ORDER = "replace_order";

    public static final String AIGC_REPLACE_CODE = "aigcReplace";

    public static final String AIGC_COUPON = "aigc_coupon_";

    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @QMapConfig(value = "position.properties", key = "aigc_strategy_image_url_template", defaultValue = "https://qimgs.qunarzz.com/mkt_dmp_0001/$$#####$$.png")
    private String imageUrlTemplate;

    @QMapConfig(value = "position.properties", key = "aigc_strategy_max_amount", defaultValue = "200")
    private int maxAmount;

    @QMapConfig(value = "position.properties", key = "aigc_strategy_white_user_set", defaultValue = "")
    private Set<String> aigcStrategyWhiteUserSet;

    @QMapConfig(value = "position.properties", key = "aigc_strategy_white_image_url", defaultValue = "https://qimgs.qunarzz.com/mkt_dmp_0001/4b3fbc4940154752012004f945e554b4.png")
    private String aigcStrategyWhiteImageUrl;

    @Resource
    private AigcInvoker aigcInvoker;

    @Resource
    private CouponAmountDqInvoker couponAmountDqInvoker;
    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyContext.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();

        // 素材替换
        replaceContent(conditionConfig.getValue1(), strategyContext);

        return createSuccessResult(strategyContext);
    }


    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = new CrowdCondition();
        crowdCondition.setValue(values.get(0).getConditionConfig().getValue1());
        crowdCondition.setCode(AIGC_REPLACE_CODE);
        crowdCondition.setConfigKey(REPLACE_ORDER);
        return Lists.newArrayList(crowdCondition);
    }


    private void replaceContent(String orders, PositionStrategyContext strategyContext) {
        long startTime = System.currentTimeMillis();
        try {
            strategyContext.getResultInfo().setStrategy(this.getClass().getSimpleName());

            if (StringUtils.isEmpty(orders)) {
                log.info("[AigcReplaceStrategy]帧号为空, orders={}, strategyContext={}", orders, JsonUtils.toJson(strategyContext));
                QMonitor.recordOne("aigc_replace_strategy_files_or_orders_empty");
                return;
            }

            PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain();
            String activityCode = promoteActivityStrategyHistoryDomain.getActivityCode();
            String oldConfigJson = promoteActivityStrategyHistoryDomain.getContentConfig();
            UserRequestContext userRequestContext = strategyContext.getUserRequestContext();

            // 解析原始配置
            List<ContentConfigDTO> contentConfigList = JsonUtils.fromJson(oldConfigJson, JsonUtils.buildCollectionType(List.class, ContentConfigDTO.class));
            if (CollectionUtils.isEmpty(contentConfigList)) {
                log.info("[AigcReplaceStrategy]配置内容解析异常, orders={}, strategyContext={}", orders, JsonUtils.toJson(strategyContext));
                QMonitor.recordOne("aigc_replace_strategy_parse_content_config_error");
                return;
            }

            // 分割待更新的帧号
            List<String> orderList = CommonConstant.SPLITTER_COMMA.splitToList(orders.trim());

            // 遍历配置, 替换对应帧号的配置
            for (int i = 0; i < contentConfigList.size(); i++) {
                // 如果包含当前帧号, 则替换配置
                if (orderList.contains(String.valueOf(i + 1))) {
                    replaceImageUrl(strategyContext.getResultInfo(), contentConfigList.get(i), activityCode, userRequestContext);
                }
            }

            OBJECT_MAPPER.setSerializationInclusion(JsonInclude.Include.NON_NULL);
            String newConfigJson = OBJECT_MAPPER.writeValueAsString(contentConfigList);
            if (StringUtils.isEmpty(newConfigJson)) {
                log.error("[AigcReplaceStrategy]json化配置失败, orders={}, strategyContext={}", orders, JsonUtils.toJson(strategyContext));
                QMonitor.recordOne("aigc_replace_strategy_replace_fail", ImmutableMap.of("activityCode", activityCode));
                return;
            }

            log.info("[AigcReplaceStrategy]配置替换, activityCode={}, orders={}, 老配置={}, 新配置={}", activityCode, orders, oldConfigJson, newConfigJson);
            QMonitor.recordOne("aigc_replace_strategy_replace", ImmutableMap.of("activityCode", activityCode));
            promoteActivityStrategyHistoryDomain.setContentConfig(newConfigJson);

        } catch (Exception e) {
            log.error("[AigcReplaceStrategy]配置替换处理异常, orders={}, strategyContext={}", orders, JsonUtils.toJson(strategyContext), e);
            QMonitor.recordOne("aigc_replace_strategy_replace_error");
        } finally {
            QMonitor.recordQuantile("aigc_replace_strategy_replace", System.currentTimeMillis() - startTime);
        }
    }


    /**
     * 核心替换逻辑
     *
     * @param oldConfig          老配置
     * @param activityCode       活动code
     * @param userRequestContext 请求上下文
     */
    private void replaceImageUrl(PositionStrategyContext.ResultInfo resultInfo, ContentConfigDTO oldConfig, String activityCode, UserRequestContext userRequestContext) {
        try {
            // 白名单校验
            if (aigcStrategyWhiteUserSet.contains(userRequestContext.getUid()) || aigcStrategyWhiteUserSet.contains(userRequestContext.getUserName())) {
                log.info("aigc_replace_strategy_white_valid, activityCode={}, uid={}, userName={}, oldImageUrl={}, newImageUrl={}"
                        , activityCode, userRequestContext.getUid(), userRequestContext.getUserName(), oldConfig.getImageUrl(), aigcStrategyWhiteImageUrl);
                oldConfig.setImageUrl(aigcStrategyWhiteImageUrl);
                return;
            }

            // 获取用户意图业务线
            UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(userRequestContext, null);
            if (Objects.isNull(userIntention) || StringUtils.isEmpty(userIntention.getIntentionBiz())) {
                log.info("aigc_replace_strategy_get_user_intention_empty, activityCode={}, userName={}, userId={}, uid={}"
                        , activityCode, userRequestContext.getUserName(), userRequestContext.getUserId(), userRequestContext.getUid());
                QMonitor.recordOne("aigc_replace_strategy_get_user_intention_empty", ImmutableMap.of("activityCode", activityCode));
                return;
            }
            String intentBiz = userIntention.getIntentionBiz();

            // 调用公共查券接口
            CouponAmountResponse.CouponMaxAmount couponMaxAmount = couponAmountDqInvoker.getMaxCouponAmount(userRequestContext.getUserId(), intentBiz);
            if (Objects.isNull(couponMaxAmount) || StringUtils.isEmpty(couponMaxAmount.getBiz()) || Objects.isNull(couponMaxAmount.getValue())) {
                log.info("aigc_replace_strategy_get_coupon_max_amount_null, activityCode={}, intentBiz={}, userRequestContext={}"
                        , activityCode, intentBiz, JsonUtils.toJson(userRequestContext));
                QMonitor.recordOne("aigc_replace_strategy_get_coupon_max_amount_null", ImmutableMap.of("activityCode", activityCode));
                return;
            }

            // 获取aigc图片url（如遇券金额是小数则向下取整）
            String aigcImageUrl = getAigcImageUrl(couponMaxAmount.getBiz(), couponMaxAmount.getValue().setScale(0, RoundingMode.FLOOR).intValueExact());
            if (StringUtils.isEmpty(aigcImageUrl)) {
                log.info("aigc_replace_strategy_get_aigc_image_url_empty, activityCode={}, intentBiz={}, couponMaxAmount={}, userRequestContext={}"
                        , activityCode, intentBiz, JsonUtils.toJson(couponMaxAmount), JsonUtils.toJson(userRequestContext));
                QMonitor.recordOne("aigc_replace_strategy_get_aigc_image_url_empty", ImmutableMap.of("activityCode", activityCode));
                return;
            }

            // 用户意图业务线往下游传递
            resultInfo.setIntentionBiz(intentBiz);

            // 替换图片url
            log.info("aigc_replace_strategy_replace_success, activityCode={}, intentBiz={}, couponMaxAmount={}, oldImageUrl={}, newImageUrl={}"
                    , activityCode, intentBiz, JsonUtils.toJson(couponMaxAmount), oldConfig.getImageUrl(), aigcImageUrl);
            QMonitor.recordOne("aigc_replace_strategy_replace_success", ImmutableMap.of("activityCode", activityCode));
            oldConfig.setImageUrl(aigcImageUrl);
        } catch (Exception e) {
            log.error("aigc_replace_strategy_replace_error, activityCode={}, userRequestContext={}", activityCode, JsonUtils.toJson(userRequestContext), e);
            QMonitor.recordOne("aigc_replace_strategy_replace_error", ImmutableMap.of("activityCode", activityCode));
        }
    }


    /**
     * 获取待替换的aigc图片url
     *
     * @param biz    业务线，如FLIGHT
     * @param amount 券金额（元），如30
     * @return
     */
    private String getAigcImageUrl(String biz, int amount) {
        // 金额过滤
        if (amount > maxAmount || amount <= 0) {
            QMonitor.recordOne("aigc_strategy_max_amount_is_exceeded", ImmutableMap.of("biz", biz));
            return null;
        }
        // 将业务线+券金额进行拼接
        String splitStr = biz + "-" + amount;
        // 正则替换，得到完整图片url
        String imageUrl = imageUrlTemplate.replace(REPLACE_MARK, MD5Utils.md5(splitStr));
        // 缓存查询到了就直接返回图片url
        String key = AIGC_COUPON + splitStr;
        // 获取缓存的图片
        return aigcInvoker.getCacheImage(key, imageUrl);
    }
}
