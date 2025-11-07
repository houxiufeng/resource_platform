package com.qunar.marketing.resource.platform.position.config;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.position.model.vo.OptionVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfigField;
import qunar.tc.qconfig.client.spring.QTableConfig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class StaticParamStrategyConfig {
    private static Map<String, StaticParamStrategyData> staticParamStrategyDataMap = new HashMap<>();

    @QTableConfig("static_param_strategy_config.t")
    private void onChange(List<StaticParamStrategyData> staticParamStrategyDataList) throws ServiceException {
        try {
            Map<String, StaticParamStrategyData> map = staticParamStrategyDataList.stream().collect(Collectors.toMap(StaticParamStrategyData::getStrategyName, Function.identity()));
            if (map.size() != staticParamStrategyDataList.size()) {
                log.error("static_param_strategy_config_duplicate_error");
                QMonitor.recordOne("static_param_strategy_config_duplicate_error");
                return;
            }
            this.staticParamStrategyDataMap = map;
        } catch (Exception e) {
            log.error("load_static_param_strategy_config_error", e);
            QMonitor.recordOne("load_static_param_strategy_config_error");
            throw new ServiceException(ErrorEnum.STATIC_PARAM_STRATEGY_ERROR.getCode(), ErrorEnum.STATIC_PARAM_STRATEGY_ERROR.getMessage());
        }

    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StaticParamStrategyData {
        /**
         * 策略名：bdSource,model,loginStatus, bizLine, os
         */
        private String strategyName;
        /**
         * 描述:渠道来源, 机型, 登录状态, 业务线, 操作系统
         */
        private String description;

        /**
         * 静态字段
         */
        private String fieldName;
        /**
         * 策略服务:CommonStrategy,LoginStatusStrategy,OsStrategy,BizLineStrategy
         */
        private String strategyService;

        /**
         * 选项列表
         */
        @QConfigField(value = OptionVo.OptionFieldTranslator.class)
        private List<OptionVo.Option> options;
    }

    public static StaticParamStrategyData getStaticParamStrategy(String strategyName) {
        return staticParamStrategyDataMap.get(strategyName);
    }

    public static List<StaticParamStrategyData> findAllStaticParamStrategy() {
        return staticParamStrategyDataMap.values().stream().collect(Collectors.toList());
    }



}
