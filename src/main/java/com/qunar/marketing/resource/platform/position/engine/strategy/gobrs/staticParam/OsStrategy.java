package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.engine.enums.OperationSystemEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;

import lombok.extern.slf4j.Slf4j;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class OsStrategy implements StaticStrategy {
    @Override
    public boolean checkParam(UserRequestContext userRequestContext, String staticKey, String staticVal) {
        Cparam cparam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);
        if (cparam == null || StringUtils.isBlank(cparam.getVid())) {
            QMonitor.recordOne("static_strategy_os_in_not_known");
            return OperationSystemEnum.ADR.getCode().equals(staticVal);
        }
        if (cparam.getVid().startsWith(OperationSystemEnum.ADR.getVid())) {
            QMonitor.recordOne("static_strategy_os_in_adr");
            return OperationSystemEnum.ADR.getCode().equals(staticVal);
        }
        if (cparam.getVid().startsWith(OperationSystemEnum.HARMONY.getVid())) {
            QMonitor.recordOne("static_strategy_os_in_harmony");
            return OperationSystemEnum.HARMONY.getCode().equals(staticVal);
        }
        QMonitor.recordOne("static_strategy_os_in_ios");
        return OperationSystemEnum.IOS.getCode().equals(staticVal);
    }
}
