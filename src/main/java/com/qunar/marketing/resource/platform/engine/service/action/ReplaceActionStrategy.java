package com.qunar.marketing.resource.platform.engine.service.action;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.engine.service.action.replace.AbstractReplacer;
import com.qunar.marketing.resource.platform.position.demo.ConditionModel;
import com.qunar.marketing.resource.platform.position.model.dto.ContentConfigDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.util.*;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @Author zichengc.li
 * @Date 2025/1/6 14:39
 * @Description 替换行为处理
 */
@Slf4j
@Service("replaceAction")
public class ReplaceActionStrategy extends AbstractActionStrategy {

    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @QMapConfig(value = "resource.properties", key = "replace_action_not_skip_pos_code_black", defaultValue = "wxBizBottom")
    private Set<String> notSkipPosCodeBlackSet;

    @Resource
    private Map<String, AbstractReplacer> abstractReplacerMap;


    @Override
    public ActionResult doExecute(ActionContext actionContext) throws Exception {
        boolean replaceFlag = false;
        Long strategyId = actionContext.getStrategyConfig().getId();
        String identifier = actionContext.getReqContext().getUserIdentifierId();
        String activityCode = actionContext.getStrategyConfig().getActivityCode();

        // 反序列化原始的素材配置
        List<ContentConfigDTO> contentConfigList = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, ContentConfigDTO.class));
        if (CollectionUtils.isEmpty(contentConfigList)) {
            log.info("replace_strategy_parse_config_error, strategyId={}, identifier={}, contentConfig={}", strategyId, identifier, actionContext.getStrategyConfig().getContentConfig());
            QMonitor.recordOne("replace_strategy_parse_config_error", ImmutableMap.of("activityCode", activityCode));
            return failResult(FailReasonEnum.CONFIG_GET_NULL);
        }

        // 遍历替换策略组
        Map<String, ConditionModel> replaceConfigMap = actionContext.getActionContent().stream().collect(Collectors.toMap(ConditionModel::getConfigKey, v -> v, (k1, k2) -> k1));

        // 获取 所选的帧号列表
        List<String> frameList = Optional.ofNullable(replaceConfigMap.get(ActionConstant.REPLACE_FRAME))
                .map(ConditionModel::getValue)
                .map(String::trim)
                .map(SPLITTER_COMMA::splitToList)
                .orElse(Collections.emptyList());

        // 获取 所选的字段列表
        List<String> fieldList = Optional.ofNullable(replaceConfigMap.get(ActionConstant.REPLACE_FIELD))
                .map(ConditionModel::getValue)
                .map(String::trim)
                .map(SPLITTER_COMMA::splitToList)
                .orElse(Collections.emptyList());

        // 获取 所选的替换策略
        AbstractReplacer replaceStrategy = Optional.ofNullable(replaceConfigMap.get(ActionConstant.REPLACE_STRATEGY))
                .map(ConditionModel::getValue)
                .map(String::trim)
                .map(x -> abstractReplacerMap.get(x))
                .orElse(null);

        if (CollectionUtils.isEmpty(frameList) || CollectionUtils.isEmpty(fieldList) || replaceStrategy == null) {
            log.info("replace_strategy_action_content_error, frameList={}, fieldList={}, replaceStrategy={}, activityCode={}, userName={}",
                    frameList, fieldList, replaceStrategy, activityCode, actionContext.getReqContext().getUserName());
            QMonitor.recordOne("replace_strategy_action_content_error", ImmutableMap.of("activityCode", activityCode));
            return failResult(FailReasonEnum.PARAM_ILLEGAL);
        }

        // 执行替换策略
        Map<String, String> strategyResultMap = replaceStrategy.execute(
                ReplaceRequest.builder().frameList(frameList).fieldList(fieldList).actionContext(actionContext).build());
        if (MapUtils.isEmpty(strategyResultMap)) {
            log.info("replace_strategy_result_map_empty, strategyId={}, identifier={}, frameList={}, fieldList={}", strategyId, identifier, JsonUtils.toJson(frameList), JsonUtils.toJson(fieldList));
            QMonitor.recordOne("replace_strategy_result_map_empty", ImmutableMap.of("activityCode", activityCode));
            // 替换黑名单（如在黑名单中，则直接返回空，不做素材替换与处理）
            if (notSkipPosCodeBlackSet.contains(actionContext.getReqContext().getResourcePosCode())) {
                return failResult(FailReasonEnum.RESULT_EMPTY, "替换策略=" + replaceStrategy.getClass().getSimpleName());
            }
            return failSkipResult(FailReasonEnum.RESULT_EMPTY, "替换策略=" + replaceStrategy.getClass().getSimpleName());
        }

        // 进行素材替换
        for (int i = 0; i < contentConfigList.size(); i++) {
            // 进行帧号过滤
            if (frameList.contains(String.valueOf(i + 1))) {
                ContentConfigDTO contentConfigDTO = contentConfigList.get(i);
                // 将待替换的字段值注入素材配置里
                strategyResultMap.forEach((fieldName, fieldValue) -> setPropertyByName(contentConfigDTO, fieldName, fieldValue));
                replaceFlag = true;
            }
        }

        // 未替换素材，直接结束
        if (!replaceFlag) {
            log.info("replace_strategy_config_replace_fail, identifier={}, activityCode={}, actionContent={}", identifier, activityCode, JsonUtils.toJson(actionContext.getActionContent()));
            QMonitor.recordOne("replace_strategy_config_replace_fail", ImmutableMap.of("activityCode", activityCode));
            return failResult(FailReasonEnum.RESULT_FAIL);
        }

        // 序列化替换后的素材配置，并排除为空的属性
        String newConfigJson = OBJECT_MAPPER.writeValueAsString(contentConfigList);

        // 替换素材配置
        log.info("replace_strategy_config_replace_success, identifier={}, activityCode={}, actionContent={}, 老配置={}, 新配置={}"
                , identifier, activityCode, JsonUtils.toJson(actionContext.getActionContent()), actionContext.getStrategyConfig().getContentConfig(), newConfigJson);
        QMonitor.recordOne("replace_strategy_config_replace_success", ImmutableMap.of("activityCode", activityCode));
        actionContext.getStrategyConfig().setContentConfig(newConfigJson);
        return successResult();
    }


    /**
     * 通过属性名设置属性值
     *
     * @param object
     * @param propertyName
     * @param propertyValue
     */
    private void setPropertyByName(Object object, String propertyName, Object propertyValue) {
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
