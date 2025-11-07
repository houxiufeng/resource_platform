package com.qunar.marketing.resource.platform.position.config;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.marketing.resource.platform.position.engine.enums.OperationSystemEnum;
import com.qunar.marketing.resource.platform.position.engine.enums.OperatorEnum;
import com.qunar.marketing.resource.platform.position.model.vo.OptionVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QTableConfig;

import java.util.List;
import java.util.Map;

/**
 * @Author zichengc.li
 * @Date 2024/3/25 17:04
 * @Description
 */
@Slf4j
@Component
public class ResourceRuleFiledConfig {
    private static Map<String, List<OptionVo.Option>> resourceRuleFiledOptionVoMap;

    @QTableConfig("resource_rule_filed.t")
    private static void parse(List<ResourceRuleFiled> configs) {

        Map<String, List<OptionVo.Option>> tempMap = Maps.newHashMap();
        configs.forEach(s -> {
            List<OptionVo.Option> optionVos = tempMap.get(s.getResourceCode() + "_" + s.getStrategy());
            if (optionVos == null) {
                optionVos = Lists.newArrayList(OptionVo.Option.builder().label(s.getLabel()).value(s.getValue()).build());
                tempMap.put(s.getResourceCode() + "_" + s.getStrategy(), optionVos);
            } else {
                optionVos.add(OptionVo.Option.builder().label(s.getLabel()).value(s.getValue()).build());
            }

        });
        resourceRuleFiledOptionVoMap = tempMap;


    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResourceRuleFiled {
        /**
         * 资源位code码
         */
        private String resourceCode;
        /**
         * value
         */
        private String value;

        private String label;
        /**
         * 策略名字
         */
        private String strategy;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Version {
        /**
         * 版本号
         */
        private String version;
        /**
         * osSystem
         */
        private OperationSystemEnum osSystem;
        /**
         * 运算符
         */
        private OperatorEnum operator;
    }


    public static List<OptionVo.Option> getResourceRuleFiled(String resourceCode, String strategy) {
        List<OptionVo.Option> options = resourceRuleFiledOptionVoMap.get(resourceCode + "_" + strategy);
        if (options == null) {
            return Lists.newArrayList();
        }
        return options;
    }

}
