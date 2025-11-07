package com.qunar.marketing.resource.platform.engine.service.rule;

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
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.concurrent.ExecutionException;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.*;

@Slf4j
@Task(value = RuleConstant.CLIENT_VERSION_CONTROL_RULE)
@StrategyInfo(name = "客户端版本控制", code = RuleConstant.CLIENT_VERSION_CONTROL_RULE, desc = "客户端版本控制")
public class ClientVersionControlRuleStrategy extends AbstractRuleStrategy {

    String versionRegex = "^\\d+(\\.\\d+){0,2}$";

    @SneakyThrows
    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws ExecutionException {
        boolean versionCheck;
        if (StringUtils.isNotBlank(ruleContext.getReqContext().getCParam())) {
            // 处理APP对比逻辑
            versionCheck = handleApp(ruleContext.getReqContext().getCParam(), ruleConfig);
        } else {
            // 处理微信的对比逻辑
            versionCheck = handleApplet(ruleContext.getReqContext().getVersion(), ruleConfig);
        }
        if (versionCheck) {
            return successResult();
        }
        return failResult(FailReasonEnum.CHECK_NO_PASS, String.format("ruleConfig=", JsonUtils.toJson(ruleConfig)));
    }

    /**
     * 处理小程序的版控信息
     *
     * @param cParam          c参
     * @param ruleConfig      后台配置信息
     * @return
     */
    private boolean handleApp(String cParam, RuleConfig ruleConfig) {
        try {
            Cparam cparam = JsonUtils.fromJson(cParam, Cparam.class);
            if (cparam == null || StringUtils.isBlank(cparam.getVid())) {
                QMonitor.recordOne("version_control_strategy_handle_app_vid_null");
                return false;
            }

            String vid = cparam.getVid();
            if (!vid.startsWith(IOS_VID_PREFIX) && !vid.startsWith(ADR_VID_PREFIX) && !vid.startsWith(HARMONY_VID_PREFIX)) {
                QMonitor.recordOne("vid_pattern_error");
                log.error("客户端vid 格式错误，vid={}", vid);
                return false;
            }
            String configVid = vid.startsWith(IOS_VID_PREFIX) ? CommonUtils.getConfigParam(ruleConfig, RuleConstant.IOS_VERSION) :
                    vid.startsWith(ADR_VID_PREFIX) ? CommonUtils.getConfigParam(ruleConfig, RuleConstant.ADR_VERSION) : CommonUtils.getConfigParam(ruleConfig, RuleConstant.HOS_VERSION);
            if (StringUtils.isBlank(configVid)) {
                return true;
            }

            return Integer.valueOf(vid) >= Integer.valueOf(configVid);
        } catch (NumberFormatException e) {
            log.error("handle_app_version_control_error,cparam={},conditionConfig={}", JsonUtils.toJson(cParam), JsonUtils.toJson(ruleConfig), e);
            QMonitor.recordOne("handle_app_version_control_error");
            return false;
        }
    }

    /**
     * 处理小程序的版控信息
     *
     * @param version         参数版本
     * @param ruleConfig      后台配置信息
     * @return
     */
    private boolean handleApplet(String version, RuleConfig ruleConfig) {
        version = StringUtils.defaultString(version, APPLET_DEFAULT_VERSION);
        //如果版本不符合 数字.数字 这种模式，那么就不合法
        if (!version.matches(versionRegex)) {
            log.info("小程序版本号格式错误:version={}", version);
            QMonitor.recordOne("applet_version_pattern_error");
            return false;
        }
        //配置后台小程序的版本
        String configAppletVersion = CommonUtils.getConfigParam(ruleConfig, RuleConstant.APPLET_VERSION);

        List<String> paramVersionList = SPLITTER_DOT.splitToList(version);
        List<String> configVersionList = SPLITTER_DOT.splitToList(configAppletVersion);

        if (paramVersionList.isEmpty() || configVersionList.isEmpty() || paramVersionList.size() != configVersionList.size()) {
            log.info("配置版本和用户客户端版本不一致，version={}，configVersion={}", version, configAppletVersion);
            QMonitor.recordOne("version_param_error");
            return false;
        }
        for (int i = 0; i < paramVersionList.size(); i++) {
            if (Integer.parseInt(paramVersionList.get(i)) < Integer.parseInt(configVersionList.get(i))) {
                return false;
            }
        }
        return true;
    }

}

