package com.qunar.marketing.resource.platform.manager.config;

import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.manager.model.option.RuleModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfig;

/**
 * @Author zichengc.li
 * @Date 2025/1/3 14:59
 * @Description
 */
@Slf4j
@Component
public class RuleOptionModelConfig {

    private static RuleModel ruleOptionModel;


    @QConfig("rule_option_model_config.json")
    private void onChange(String json) {
        ruleOptionModel = JsonUtils.fromJson(json, RuleModel.class);
    }


    public static RuleModel getConfig() {
        return ruleOptionModel;
    }


}
