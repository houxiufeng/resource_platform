package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gobrs.async.core.anno.Task;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.config.ActivityMaterialGroupConfig;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.model.dto.ContentConfigDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2024/1/18 16:19
 * @Description 配置替换策略
 */
@Slf4j
@Task(value = "replace")
@StrategyInfo(name = "配置替换", code = "replace", desc = "配置替换")
public class ConfigReplaceStrategy extends AbstractPositionStrategy {

    public static final String REPLACE = "replace";

    public static final String REPLACE_FIELD = "replace_field";

    public static final String REPLACE_ORDER = "replace_order";

    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final Splitter COMMA_SPLITTER = Splitter.on(",");


    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyContext.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String fields = conditionConfig.getValue1();
        String orders = conditionConfig.getValue2();

        // 素材配置替换
        replaceContent(fields, orders, strategyContext);

        return createSuccessResult(strategyContext);
    }


    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        return Lists.newArrayList(
                buildCrowdCondition(REPLACE_FIELD, values.get(0).getConditionConfig().getValue1()),
                buildCrowdCondition(REPLACE_ORDER, values.get(0).getConditionConfig().getValue2())
        );
    }


    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{REPLACE_FIELD, REPLACE_ORDER};
    }


    private void replaceContent(String fields, String orders, PositionStrategyContext strategyContext) {
        long startTime = System.currentTimeMillis();
        try {
            if (StringUtils.isEmpty(fields) || StringUtils.isEmpty(orders)) {
                log.info("[ConfigReplaceStrategy]字段或帧号为空, fields={}, orders={}, strategyContext={}", fields, orders, JsonUtils.toJson(strategyContext));
                QMonitor.recordOne("config_replace_strategy_files_or_orders_empty");
                return;
            }

            PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain();
            String activityCode = promoteActivityStrategyHistoryDomain.getActivityCode();
            String oldConfigJson = promoteActivityStrategyHistoryDomain.getContentConfig();

            // 分割待更新的字段和帧号
            List<String> fieldList = COMMA_SPLITTER.splitToList(fields.trim());
            List<String> orderList = COMMA_SPLITTER.splitToList(orders.trim());

            // 解析原始配置
            List<ContentConfigDTO> contentConfigList = JsonUtils.fromJson(oldConfigJson, JsonUtils.buildCollectionType(List.class, ContentConfigDTO.class));
            if (CollectionUtils.isEmpty(contentConfigList)) {
                log.info("[ConfigReplaceStrategy]配置内容解析异常, fields={}, orders={}, strategyContext={}", fields, orders, JsonUtils.toJson(strategyContext));
                QMonitor.recordOne("config_replace_strategy_parse_content_config_error");
                return;
            }

            boolean flag = false;
            for (int i = 0; i < contentConfigList.size(); i++) {
                // 如果包含当前帧号, 则替换配置
                if (orderList.contains(String.valueOf(i + 1))) {
                    replace(contentConfigList.get(i), fieldList, activityCode);
                    flag = true;
                }
            }

            OBJECT_MAPPER.setSerializationInclusion(JsonInclude.Include.NON_NULL);
            String newConfigJson = OBJECT_MAPPER.writeValueAsString(contentConfigList);
            if (StringUtils.isEmpty(newConfigJson)) {
                log.error("[ConfigReplaceStrategy]json化配置失败, fields={}, orders={}, strategyContext={}", fields, orders, JsonUtils.toJson(strategyContext));
                QMonitor.recordOne("config_replace_strategy_replace_fail", ImmutableMap.of("activityCode", activityCode));
                return;
            }

            log.info("[ConfigReplaceStrategy]配置替换{}, activityCode={}, fields={}, orders={}, 老配置={}, 新配置={}", flag, activityCode, fields, orders, oldConfigJson, newConfigJson);
            QMonitor.recordOne("config_replace_strategy_replace_" + flag, ImmutableMap.of("activityCode", activityCode));
            promoteActivityStrategyHistoryDomain.setContentConfig(newConfigJson);

        } catch (Exception e) {
            log.error("[ConfigReplaceStrategy]配置替换处理异常, fields={}, orders={}, strategyContext={}", fields, orders, JsonUtils.toJson(strategyContext), e);
            QMonitor.recordOne("config_replace_strategy_replace_error");
        } finally {
            QMonitor.recordQuantile("config_replace_strategy_replace", System.currentTimeMillis() - startTime);
        }
    }


    private List<String> splitter(String value, String separator) {
        return Splitter.on(separator).splitToList(value.trim());
    }


    private CrowdCondition buildCrowdCondition(String configKey, String value) {
        CrowdCondition crowdCondition = new CrowdCondition();
        crowdCondition.setValue(value);
        crowdCondition.setConfigKey(configKey);
        crowdCondition.setCode(ConfigReplaceStrategy.REPLACE);
        return crowdCondition;
    }


    private void replace(ContentConfigDTO oldConfig, List<String> fieldList, String activityCode) {
        ContentConfigDTO newConfig = ActivityMaterialGroupConfig.getRandomByKey(activityCode);
        if (Objects.isNull(newConfig)) {
            log.info("[ConfigReplaceStrategy]未获取到随机配置, activityCode={}, fieldList={}", activityCode, JsonUtils.toJson(fieldList));
            QMonitor.recordOne("config_replace_strategy_get_random_config_fail", ImmutableMap.of("activityCode", activityCode));
            return;
        }

        log.info("[ConfigReplaceStrategy]已获取到随机配置, activityCode={}, fieldList={}, 老配置={}, 新配置={}", activityCode, JsonUtils.toJson(fieldList), JsonUtils.toJson(oldConfig), JsonUtils.toJson(newConfig));
        QMonitor.recordOne("config_replace_strategy_get_random_config_success", ImmutableMap.of("activityCode", activityCode));

        for (String fieldName : fieldList) {
            Object valueObj = getPropertyByName(newConfig, fieldName);
            if (Objects.isNull(valueObj)) {
                log.info("[ConfigReplaceStrategy]已获取随机配置, activityCode={}, fieldList={}, 老配置={}, 新配置={}", activityCode, JsonUtils.toJson(fieldList), JsonUtils.toJson(oldConfig), JsonUtils.toJson(newConfig));
                QMonitor.recordOne("config_replace_strategy_get_random_config_success", ImmutableMap.of("activityCode", activityCode));
                continue;
            }
            setPropertyByName(oldConfig, fieldName, valueObj);
        }
    }


    /**
     * 通过属性名设置属性值
     *
     * @param object
     * @param propertyName
     * @param propertyValue
     */
    public static void setPropertyByName(Object object, String propertyName, Object propertyValue) {
        try {
            Field field = object.getClass().getDeclaredField(propertyName);
            field.setAccessible(true);
            field.set(object, propertyValue);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            log.error("[ConfigReplaceStrategy]通过反射设值属性值异常, propertyName={}, propertyValue={}, object={}", propertyName, propertyValue, JsonUtils.toJson(object), e);
            QMonitor.recordOne("config_replace_strategy_set_property_by_name_error");
        }
    }


    /**
     * 通过属性名获取属性值
     *
     * @param object
     * @param propertyName
     * @return
     */
    public static Object getPropertyByName(Object object, String propertyName) {
        try {
            Field field = object.getClass().getDeclaredField(propertyName);
            field.setAccessible(true);
            return field.get(object);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            log.error("[ConfigReplaceStrategy]通过反射获取属性值异常, propertyName={}, object={}", propertyName, JsonUtils.toJson(object), e);
            QMonitor.recordOne("config_replace_strategy_get_property_by_name_error");
            return null;
        }
    }


}
