package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;

import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @Author zichengc.li
 * @Date 2025/1/6 14:42
 * @Description 替换策略基类
 */
@Slf4j
public abstract class AbstractReplacer {


    /**
     * 开始替换
     *
     * @param replaceRequest 替换请求参数
     * @return 替换结果
     */
    public Map<String, String> execute(ReplaceRequest replaceRequest) {
        try {
            // 获取替换结果（key：待替换字段，value：待替换的值）
            Map<String, String> fieldResultMap = doExecute(replaceRequest, Maps.newHashMap());

            // 过滤替换结果
            Map<String, String> afterFilterMap = fieldResultMap.entrySet().stream()
                    // 替换值为空过滤  &&  替换字段过滤
                    .filter(entry -> Objects.nonNull(entry.getValue()) && replaceRequest.getFieldList().contains(entry.getKey()))
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

            // 返回替换结果
            boolean replaceSuccess = MapUtils.isNotEmpty(afterFilterMap);
            QMonitor.recordOne("action_replacer_execute_" + replaceSuccess, ImmutableMap.of("strategy", this.getClass().getSimpleName()));
            return afterFilterMap;
        } catch (Exception e) {
            log.error("action_replacer_execute_error, replaceRequest={}", JsonUtils.toJson(replaceRequest), e);
            QMonitor.recordOne("action_replacer_execute_error", ImmutableMap.of("strategy", this.getClass().getSimpleName()));
            return null;
        } finally {
            QMonitor.recordOne("action_replacer_execute_total", ImmutableMap.of("strategy", this.getClass().getSimpleName()));
        }
    }


    /**
     * 获取替换结果
     *
     * @param replaceRequest 替换请求参数
     * @param fieldResultMap 初始的替换结果
     * @return 替换结果
     * @throws Exception
     */
    public abstract Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception;


}
