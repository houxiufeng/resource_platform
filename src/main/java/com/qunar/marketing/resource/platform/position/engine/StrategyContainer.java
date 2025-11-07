package com.qunar.marketing.resource.platform.position.engine;

import com.qunar.base.meerkat.exception.SystemException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class StrategyContainer {

    private static ConcurrentHashMap<String, BizStrategy> strategyMap = new ConcurrentHashMap<>();

    public static Map<String, BizStrategy> getAllCrowdStrategies() {
        return strategyMap;
    }

    public static void registerCrowdStrategy(AbstractPositionStrategy bizStrategy) {
        if (Objects.isNull(bizStrategy)) {
            throw new SystemException(null, "策略处理器不能为空");
        }
        StrategyInfo strategyInfo = bizStrategy.getClass().getAnnotation(StrategyInfo.class);
        if (strategyInfo == null) {
            log.info("当前策略未配置策略描述信息 " + bizStrategy.getClass().getName());
            return;
        }
        String errorMsg = checkStrategyBeanConfig(bizStrategy);
        if (StringUtils.isNotBlank(errorMsg)) {
            throw new SystemException(null, "人群策略Bean配置有误:" + errorMsg);
        }

        String code = strategyInfo.code();
        if (strategyMap.contains(code)) {
            log.warn("code " + strategyInfo.code() + "已注册" + bizStrategy.getClass().getName());
            return;
        }

        BizStrategy existStrategy = strategyMap.putIfAbsent(code, bizStrategy);
        if (existStrategy != null) {
            log.warn(strategyInfo.code() + " 已注册" + bizStrategy.getClass().getName());
            return;
        }
    }

    private static String checkStrategyBeanConfig(AbstractPositionStrategy bizStrategy) {
        StrategyInfo strategyInfo = bizStrategy.getClass().getAnnotation(StrategyInfo.class);
        if (strategyInfo == null) {
            return null;
        }
        if (StringUtils.isBlank(strategyInfo.desc())) {
            return "策略描述不能为空" + bizStrategy.getClass().getName();
        }
        if (StringUtils.isBlank(strategyInfo.code())) {
            return "策略编码不能为空" + bizStrategy.getClass().getName();
        }
        if (StringUtils.isBlank(strategyInfo.name())) {
            return "系统名称不能为空" + bizStrategy.getClass().getName();
        }
        return null;

    }

    public static BizStrategy getStrategy(String sysUniqueName) {
        BizStrategy result = strategyMap.get(sysUniqueName);
        if (result == null) {
            throw new RuntimeException("获取不在的code策略" + sysUniqueName);
        }
        return result;
    }
}
