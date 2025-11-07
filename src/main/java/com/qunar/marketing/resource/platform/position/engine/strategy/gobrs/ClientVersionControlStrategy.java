package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.*;

@Task(value = "clientVersionControl")
@Slf4j
@StrategyInfo(name = "客户端版本控制", code = "clientVersionControl", desc = "客户端版本控制")
public class ClientVersionControlStrategy extends AbstractPositionStrategy {

    private static final String CLIENT_VERSION_CONTROL_CODE = "clientVersionControl";

    /**
     * ios 版本
     */
    private static final String IOS_VERSION = "iosVersionControl";

    /**
     * adr 版本
     */
    private static final String ADR_VERSION = "adrVersionControl";


    /**
     * 小程序版本
     */
    private static final String APPLET_VERSION = "appletVersionControl";

    String versionRegex = "^\\d+(\\.\\d+){0,2}$";

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyParam.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        // 和前端约定好了 value1 为ios 版本，value2 为adr 版本 value3 为小程序版本
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();

        boolean versionCheck;
        if (StringUtils.isNotBlank(strategyParam.getUserRequestContext().getCParam())) {
            // 处理APP对比逻辑
            versionCheck = handleApp(strategyParam.getUserRequestContext().getCParam(), conditionConfig);
        } else {
            // 处理微信的对比逻辑
            versionCheck = handleApplet(strategyParam.getUserRequestContext().getVersion(), conditionConfig);
        }
        if (versionCheck) {
            return createSuccessResult(strategyParam, String.format("value1={},value2={},value3={}", conditionConfig.getValue1(), conditionConfig.getValue2(), conditionConfig.getValue3()));
        }
        return createFailedResult(strategyParam, String.format("value1={},value2={},value3={}", conditionConfig.getValue1(), conditionConfig.getValue2(), conditionConfig.getValue3()));
    }

    /**
     * 处理小程序的版控信息
     *
     * @param cParam          c参
     * @param conditionConfig 后台配置信息
     * @return
     */
    private boolean handleApp(String cParam, ConditionConfig conditionConfig) {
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
            String configVid = vid.startsWith(IOS_VID_PREFIX) ? conditionConfig.getValue1() : vid.startsWith(ADR_VID_PREFIX) ? conditionConfig.getValue2() : conditionConfig.getValue4();
            if (StringUtils.isBlank(configVid)) {
                return true;
            }

            return Integer.valueOf(vid) >= Integer.valueOf(configVid);
        } catch (NumberFormatException e) {
            log.error("handle_app_version_control_error,cparam={},conditionConfig={}", JsonUtils.toJson(cParam), JsonUtils.toJson(conditionConfig), e);
            QMonitor.recordOne("handle_app_version_control_error");
            return false;
        }
    }

    /**
     * 处理小程序的版控信息
     *
     * @param version         参数版本
     * @param conditionConfig 后台配置信息
     * @return
     */
    private boolean handleApplet(String version, ConditionConfig conditionConfig) {
        version = StringUtils.defaultString(version, APPLET_DEFAULT_VERSION);
        //如果版本不符合 数字.数字 这种模式，那么就不合法
        if (!version.matches(versionRegex)) {
            log.info("小程序版本号格式错误:version={}", version);
            QMonitor.recordOne("applet_version_pattern_error");
            return false;
        }
        //配置后台小程序的版本
        String configAppletVersion = conditionConfig.getValue3();
        if (StringUtils.isBlank(configAppletVersion)) {
            return true;
        }

        List<String> paramVersionList = PERIOD_SPLITTER.splitToList(version);
        List<String> configVersionList = PERIOD_SPLITTER.splitToList(configAppletVersion);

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

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        List<CrowdCondition> crowdConditions = new ArrayList<>();
        // 标签编码
        CrowdCondition iosVersionCondition = new CrowdCondition();
        iosVersionCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        iosVersionCondition.setCode(CLIENT_VERSION_CONTROL_CODE);
        iosVersionCondition.setName("ios版本信息");
        iosVersionCondition.setConfigKey(IOS_VERSION);
        crowdConditions.add(iosVersionCondition);
        // 标签主键
        CrowdCondition adrVersionCondition = new CrowdCondition();
        adrVersionCondition.setValue(crowdCondition.getConditionConfig().getValue2());
        adrVersionCondition.setCode(CLIENT_VERSION_CONTROL_CODE);
        adrVersionCondition.setName("adr版本信息");
        adrVersionCondition.setConfigKey(ADR_VERSION);
        crowdConditions.add(adrVersionCondition);
        // 匹配值
        CrowdCondition appletVersionCondition = new CrowdCondition();
        appletVersionCondition.setValue(crowdCondition.getConditionConfig().getValue3());
        appletVersionCondition.setCode(CLIENT_VERSION_CONTROL_CODE);
        appletVersionCondition.setName("小程序版本信息");
        appletVersionCondition.setConfigKey(APPLET_VERSION);
        crowdConditions.add(appletVersionCondition);
        return crowdConditions;
    }

    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{IOS_VERSION, ADR_VERSION, APPLET_VERSION};
    }
}
