package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gobrs.async.core.anno.Task;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.model.dto.ContentConfigDTO;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceContentRequest;
import com.qunar.marketing.resource.platform.position.service.replace.ReplaceStrategy;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @Author zichengc.li
 * @Date 2024/3/25 20:59
 * @Description
 */
@Slf4j
@Task(value = "replaceContent")
@StrategyInfo(name = "素材策略替换", code = "replaceContent", desc = "素材策略替换")
public class ReplaceContentStrategy extends AbstractPositionStrategy {

    public static final String CODE = "replaceContent";

    public static final String REPLACE_ORDER = "replace_order";

    public static final String REPLACE_FIELD = "replace_field_strategy";

    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    static {
        OBJECT_MAPPER.setSerializationInclusion(JsonInclude.Include.NON_NULL);
    }

    @Resource
    private Map<String, ReplaceStrategy> replaceStrategyMap;



    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyContext.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        String orders = strategyInstanceConfig.getConditionConfig().getValue1();
        String fields = strategyInstanceConfig.getConditionConfig().getValue2();

        // 素材配置替换
        replaceContent(orders, fields, strategyContext);

        return createSuccessResult(strategyContext);
    }


    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        return Lists.newArrayList(
                buildCrowdCondition(REPLACE_ORDER, values.get(0).getConditionConfig().getValue1()),
                buildCrowdCondition(REPLACE_FIELD, values.get(0).getConditionConfig().getValue2())
        );
    }

    @Override
    public String checkMngParam(List<CrowdCondition> crowdConditionList) {
        for (CrowdCondition crowdCondition : crowdConditionList) {
            if (REPLACE_FIELD.equals(crowdCondition.getConfigKey())) {
                List<Map<String, String>> fieldStrategyList = JsonUtils.fromJson(crowdCondition.getValue(), JsonUtils.buildCollectionType(List.class, Map.class));
                if (CollectionUtils.isEmpty(fieldStrategyList)) {
                    return "code:" + crowdCondition.getCode() + " configKey:" + crowdCondition.getConfigKey() + " value:" + crowdCondition.getValue() + " 格式不正确";
                }
            }
        }
        return "";
    }


    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{REPLACE_ORDER, REPLACE_FIELD};
    }


    private CrowdCondition buildCrowdCondition(String configKey, String value) {
        CrowdCondition crowdCondition = new CrowdCondition();
        crowdCondition.setCode(CODE);
        crowdCondition.setValue(value);
        crowdCondition.setConfigKey(configKey);
        return crowdCondition;
    }


    /**
     * 素素材配置替换
     *
     * @param orders          待替换的帧号
     * @param fields          待替换的字段跟所选策略
     * @param strategyContext 请求上下文
     */
    public void replaceContent(String orders, String fields, PositionStrategyContext strategyContext) {
        long startTime = System.currentTimeMillis();
        try {
            PromoteActivityStrategyHistoryDomain strategyHistoryDomain = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain();
            String activityCode = strategyHistoryDomain.getActivityCode();
            String oldConfigJson = strategyHistoryDomain.getContentConfig();

            // 解析原始素材配置
            List<ContentConfigDTO> contentConfigList = JsonUtils.fromJson(strategyHistoryDomain.getContentConfig(), JsonUtils.buildCollectionType(List.class, ContentConfigDTO.class));
            if (CollectionUtils.isEmpty(contentConfigList)) {
                log.info("replace_content_strategy_parse_content_config_error, activityCode={}, orders={}, fields={}, strategyContext={}", activityCode, orders, fields, JsonUtils.toJson(strategyContext));
                QMonitor.recordOne("replace_content_strategy_parse_content_config_error", ImmutableMap.of("activityCode", activityCode));
                return;
            }

            // 解析策略配置，  fieldStrategyList样例：[{"imageUrl":"strategy1"},{"subTitle":"strategy1"}]
            List<Map<String, String>> fieldStrategyList = JsonUtils.fromJson(fields, JsonUtils.buildCollectionType(List.class, Map.class));
            if (CollectionUtils.isEmpty(fieldStrategyList)) {
                log.info("replace_content_strategy_parse_field_strategy_error, activityCode={}, orders={}, fields={}, strategyContext={}", activityCode, orders, fields, JsonUtils.toJson(strategyContext));
                QMonitor.recordOne("replace_content_strategy_parse_field_strategy_error", ImmutableMap.of("activityCode", activityCode));
                return;
            }

            // 策略配置转换，  由 [{"imageUrl":"strategy1"},{"subTitle":"strategy1"}]   转换为   {{"strategy1":["imageUrl","subTitle"]}}
            Map<String, List<String>> strategyFieldsMap = fieldStrategyList.stream()
                    .flatMap(map -> map.entrySet().stream())
                    .collect(Collectors.groupingBy(Map.Entry::getValue, Collectors.mapping(Map.Entry::getKey, Collectors.toList())));

            // 策略执行逻辑
            Map<String, String> strategyResultMap = Maps.newHashMap();
            List<String> orderList = SPLITTER_COMMA.splitToList(orders.trim());
            for (Map.Entry<String, List<String>> entry : strategyFieldsMap.entrySet()) {
                QMonitor.recordOne("replace_content_strategy_execute", ImmutableMap.of("strategy", entry.getKey()));
                // 获取策略
                ReplaceStrategy replaceStrategy = replaceStrategyMap.get(entry.getKey());
                // 执行策略
                replaceStrategy.execute(ReplaceContentRequest.builder()
                        .orderList(orderList)
                        .fieldList(entry.getValue())
                        .strategyResultMap(strategyResultMap)
                        .resultInfo(strategyContext.getResultInfo())
                        .activityCode(strategyHistoryDomain.getActivityCode())
                        .interfaceCallResult(strategyContext.getResultInfo().getInterfaceCallResult())
                        .userRequestContext(strategyContext.getUserRequestContext()).build());
            }

            // 策略结果为空，  strategyResultMap样例：{{"imageUrl":"https://imgs.qunarzz.com/vs_ceph_vcimg/8cd67935ab2545e9d450899ba52d9b8b.png"},{"subTitle":"最高补贴200"}}
            if (MapUtils.isEmpty(strategyResultMap)) {
                log.info("replace_content_strategy_all_strategy_result_map_empty, activityCode={}, orders={}, fields={}, uid={}", activityCode, orders, fields, strategyContext.getUserRequestContext().getUid());
                QMonitor.recordOne("replace_content_strategy_all_strategy_result_map_empty", ImmutableMap.of("activityCode", activityCode));
                return;
            }

            // 帧号过滤，并将策略结果注入List
            for (int i = 0; i < contentConfigList.size(); i++) {
                if (orderList.contains(String.valueOf(i + 1))) {
                    ContentConfigDTO contentConfigDTO = contentConfigList.get(i);
                    strategyResultMap.forEach((fieldName, fieldValue) -> setPropertyByName(contentConfigDTO, fieldName, fieldValue));
                }
            }

            // 序列化List，排除为空的属性
            String newConfigJson = OBJECT_MAPPER.writeValueAsString(contentConfigList);
            if (StringUtils.isEmpty(newConfigJson)) {
                log.error("replace_content_strategy_result_serialize_error, activityCode={}, orders={}, fields={}, strategyContext={}", activityCode, orders, fields, JsonUtils.toJson(strategyContext));
                QMonitor.recordOne("replace_content_strategy_result_serialize_error", ImmutableMap.of("activityCode", activityCode));
                return;
            }

            // 替换素材配置
            log.info("replace_content_strategy_replace_success, uid={}, activityCode={}, orders={}, fields={}, 老配置={}, 新配置={}", strategyContext.getUserRequestContext().getUid(), activityCode, orders, fields, oldConfigJson, newConfigJson);
            QMonitor.recordOne("replace_content_strategy_replace_success", ImmutableMap.of("activityCode", activityCode));
            strategyHistoryDomain.setContentConfig(newConfigJson);
        } catch (Exception e) {
            log.error("replace_content_strategy_handle_error, orders={}, fields={}, strategyContext={}", orders, fields, JsonUtils.toJson(strategyContext), e);
            QMonitor.recordOne("replace_content_strategy_handle_error");
        } finally {
            QMonitor.recordQuantile("replace_content_strategy_request_total", System.currentTimeMillis() - startTime);
        }
    }


    /**
     * 通过属性名设置属性值
     *
     * @param object
     * @param propertyName
     * @param propertyValue
     */
    public void setPropertyByName(Object object, String propertyName, Object propertyValue) {
        try {
            Field field = object.getClass().getDeclaredField(propertyName);
            field.setAccessible(true);
            field.set(object, propertyValue);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            log.error("[ReplaceStrategy]通过反射设值属性值异常, propertyName={}, propertyValue={}, object={}", propertyName, propertyValue, JsonUtils.toJson(object), e);
            QMonitor.recordOne("replace_strategy_set_property_by_name_error");
        }
    }


}
