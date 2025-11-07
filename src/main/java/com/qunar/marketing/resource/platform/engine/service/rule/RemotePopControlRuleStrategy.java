package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.api.invoker.PopupLimitDqInvoker;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import lombok.extern.slf4j.Slf4j;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;

@Slf4j
@Task(value = RuleConstant.REMOTE_POP_CONTROL_RULE)
@StrategyInfo(name = "远程弹框控制", code = RuleConstant.REMOTE_POP_CONTROL_RULE, desc = "远程弹框控制")
public class RemotePopControlRuleStrategy  extends AbstractRuleStrategy{

    @Resource
    private PopupLimitDqInvoker popupLimitInvoker;
    @QMapConfig(value = "resource.properties", key = "popPage", defaultValue = "mine")
    private static String popPage;

    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig)  {
        //false:不限制，true:限制
        boolean limited = popupLimitInvoker.queryPopupLimit(ruleContext.getReqContext().getUid(), popPage);
        if (!limited) {
            PositionStrategyContext.RemotePopControl remotePopControl = PositionStrategyContext.RemotePopControl.builder()
                    .pop(ruleContext.getActivityCode())
                    .page(popPage)
                    .userName(ruleContext.getReqContext().getUid())
                    .build();
            ruleContext.getResourceContext().setRemotePopControl(remotePopControl);
            return successResult();
        }
        return failResult(FailReasonEnum.POP_LIMIT);
    }

}
