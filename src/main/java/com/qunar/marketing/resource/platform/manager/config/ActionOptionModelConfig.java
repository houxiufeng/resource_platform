package com.qunar.marketing.resource.platform.manager.config;

import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.manager.model.option.ActionModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfig;

/**
 * @Author zichengc.li
 * @Date 2025/1/3 16:17
 * @Description
 */
@Slf4j
@Component
public class ActionOptionModelConfig {

    private static ActionModel actionOptionModel;

    @QConfig("action_option_model_config.json")
    private void onChange(String json) {
        actionOptionModel = JsonUtils.fromJson(json, ActionModel.class);
    }


    public static ActionModel getConfig() {
        return actionOptionModel;
    }

}
