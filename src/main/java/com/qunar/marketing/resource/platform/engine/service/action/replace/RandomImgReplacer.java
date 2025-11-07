package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.config.ActivityMaterialGroupConfig;
import com.qunar.marketing.resource.platform.position.model.dto.ContentConfigDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2025/1/6 15:33
 * @Description 随机图片 替换
 */
@Slf4j
@Service("RandomImgReplacer")
public class RandomImgReplacer extends AbstractReplacer {


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        String activityCode = replaceRequest.getActionContext().getStrategyConfig().getActivityCode();
        ContentConfigDTO newConfig = ActivityMaterialGroupConfig.getRandomByKey(activityCode);
        if (Objects.isNull(newConfig)) {
            log.info("[ConfigReplaceStrategy]未获取到随机配置, activityCode={}", activityCode);
            QMonitor.recordOne("config_replace_strategy_get_random_config_fail", ImmutableMap.of("activityCode", activityCode));
            return fieldResultMap;
        }

        fieldResultMap.put(FieldConstant.IMAGE_URL, newConfig.getImageUrl());
        fieldResultMap.put(FieldConstant.HIDE_URL, newConfig.getHideUrl());
        return fieldResultMap;
    }


}
