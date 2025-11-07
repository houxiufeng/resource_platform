package com.qunar.marketing.resource.platform.engine.service.rule;

import com.fasterxml.jackson.databind.JavaType;
import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.config.ResourceRuleFiledConfig;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.enums.OperationSystemEnum;
import com.qunar.marketing.resource.platform.position.engine.enums.OperatorEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 10:07
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.VERSION_CONTROL_RULE)
@StrategyInfo(name = "版本控制", code = RuleConstant.VERSION_CONTROL_RULE, desc = "版本过滤")
public class VersionControlRuleStrategy extends AbstractRuleStrategy {

    String versionRegex = "^\\d+(\\.\\d+){0,2}$";


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws ExecutionException {
        boolean versionCheck;
        String versionConfig = CommonUtils.getConfigParam(ruleConfig, RuleConstant.VERSION_CONFIG);
        if (StringUtils.isNotBlank(ruleContext.getReqContext().getCParam())) {
            // 处理APP对比逻辑
            versionCheck = handleApp(ruleContext.getReqContext().getCParam(), versionConfig);
        } else {
            // 处理微信的对比逻辑
            versionCheck = handleApplet(ruleContext.getReqContext().getVersion(), versionConfig);
        }
        if (!versionCheck) {
            return failResult(FailReasonEnum.CHECK_NO_PASS, "配置值：" + versionConfig);
        }
        return successResult();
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
            version = versions.stream().filter(s -> s.getOsSystem().equals(OperationSystemEnum.ADR)).findFirst().orElse(null);
        } else {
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
