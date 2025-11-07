package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.fasterxml.jackson.databind.JavaType;
import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.config.ResourceRuleFiledConfig;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.enums.OperationSystemEnum;
import com.qunar.marketing.resource.platform.position.engine.enums.OperatorEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.Map;

@Task(value = "versionControl")
@Slf4j
@StrategyInfo(name = "版本控制", code = "versionControl", desc = "版本控制")
public class VersionControlStrategy extends AbstractPositionStrategy {

    String versionRegex = "^\\d+(\\.\\d+){0,2}$";

    @Override
    public String checkMngParam(List<CrowdCondition> crowdConditionList) {
        for (CrowdCondition crowdCondition : crowdConditionList) {
            if ("versionControl".equals(crowdCondition.getConfigKey())) {
                JavaType javaType = JsonUtils.buildCollectionType(List.class, ResourceRuleFiledConfig.Version.class);
                List<ResourceRuleFiledConfig.Version> versions = JsonUtils.fromJson(crowdCondition.getValue(), javaType);
                if (CollectionUtils.isEmpty(versions)) {
                    return "code:" + crowdCondition.getCode() + " configKey:" + crowdCondition.getConfigKey() + " value:" + crowdCondition.getValue() + " 格式不正确";
                }
            }
        }
        return "";
    }

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyParam.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);


        // 和前端约定好了 value1  就是配置的版本号
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String versionConfig = conditionConfig.getValue1();

        boolean versionCheck;
        if (StringUtils.isNotBlank(strategyParam.getUserRequestContext().getCParam())) {
            // 处理APP对比逻辑
            versionCheck = handleApp(strategyParam.getUserRequestContext().getCParam(), versionConfig);
        } else {
            // 处理微信的对比逻辑
            versionCheck = handleApplet(strategyParam.getUserRequestContext().getVersion(), versionConfig);
        }
        if (versionCheck) {
            return createSuccessResult(strategyParam, String.format("versionConfig=%s", versionConfig));
        }
        return createFailedResult(strategyParam, String.format("versionConfig=%s", versionConfig));
    }

    private boolean handleApplet(String version, String versionConfig) {
        if (StringUtils.isBlank(version)) {
            // 版本号为空说明是低版本默发最小就行
            version = "1.1.1";
        }
        //如果版本不符合 数字.数字 这种模式，那么就不合法
        if (!version.matches(versionRegex)) {
            log.info("version_invalid:{}", version);
            return false;

        }
        JavaType javaType = JsonUtils.buildCollectionType(List.class, ResourceRuleFiledConfig.Version.class);
        List<ResourceRuleFiledConfig.Version> versions = JsonUtils.fromJson(versionConfig, javaType);

        if (CollectionUtils.isEmpty(versions)) {
            return false;
        }
        ResourceRuleFiledConfig.Version resourceRuleFiledConfigVersion = versions.stream().filter(s -> s.getOsSystem().equals(OperationSystemEnum.WX)).findFirst().orElse(null);
        if (resourceRuleFiledConfigVersion == null) {
            return false;
        }
        // 微信对比 3.14.15  3.15.8 需要根据点分割对比
        String[] splitVersionConfig = resourceRuleFiledConfigVersion.getVersion().split("\\.");
        String[] splitVersion = version.split("\\.");

        // 根据对比规则进行对比
        if (resourceRuleFiledConfigVersion.getOperator().equals(OperatorEnum.GREATER_THAN)) {
            if (resourceRuleFiledConfigVersion.getVersion().equals(version)) {
                return true;
            }
            for (int i = 0; i < splitVersionConfig.length; i++) {
                int vConfig = Integer.parseInt(splitVersionConfig[i]);
                int v = Integer.parseInt(splitVersion[i]);
                if (v == vConfig) {
                    continue;
                }
                return v >= vConfig;

            }

        } else if (resourceRuleFiledConfigVersion.getOperator().equals(OperatorEnum.LESS_THAN)) {
            for (int i = 0; i < splitVersionConfig.length; i++) {
                int vConfig = Integer.parseInt(splitVersionConfig[i]);
                int v = Integer.parseInt(splitVersion[i]);
                if (v < vConfig) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean handleApp(String cParam, String versionConfig) {
        if (StringUtils.isBlank(cParam)) {
            return false;
        }
        Cparam cparam = JsonUtils.fromJson(cParam, Cparam.class);
        if (cparam == null || StringUtils.isBlank(cparam.getVid())) {
            QMonitor.recordOne("version_control_strategy_handle_app_vid_null");
            return false;
        }
        JavaType javaType = JsonUtils.buildCollectionType(List.class, ResourceRuleFiledConfig.Version.class);
        List<ResourceRuleFiledConfig.Version> versions = JsonUtils.fromJson(versionConfig, javaType);

        if (CollectionUtils.isEmpty(versions)) {
            return false;
        }
        String vid = cparam.getVid();
        // ios对比
        ResourceRuleFiledConfig.Version version;
        if (vid.startsWith(OperationSystemEnum.ADR.getVid())) {
            QMonitor.recordOne("version_control_strategy_handle_app_vid_adr_in");
            version = versions.stream().filter(s -> s.getOsSystem().equals(OperationSystemEnum.ADR)).findFirst().orElse(null);
        } else if (vid.startsWith(OperationSystemEnum.HARMONY.getVid())) {
            QMonitor.recordOne("version_control_strategy_handle_app_vid_harmony_in");
            version = versions.stream().filter(s -> s.getOsSystem().equals(OperationSystemEnum.HARMONY)).findFirst().orElse(null);
        } else {
            QMonitor.recordOne("version_control_strategy_handle_app_vid_ios_in");
            version = versions.stream().filter(s -> s.getOsSystem().equals(OperationSystemEnum.IOS)).findFirst().orElse(null);
        }
        if (version == null) {
            return false;
        }
        return handleOperate(version.getOperator(), version.getVersion(), vid);
    }

    private boolean handleOperate(OperatorEnum operatorEnum, String configVersion, String currentVersion) {
        if (operatorEnum.equals(OperatorEnum.GREATER_THAN)) {
            return Integer.parseInt(currentVersion) >= Integer.parseInt(configVersion);
        } else if (operatorEnum.equals(OperatorEnum.LESS_THAN)) {
            return Integer.parseInt(currentVersion) < Integer.parseInt(configVersion);
        }
        return false;
    }
}
