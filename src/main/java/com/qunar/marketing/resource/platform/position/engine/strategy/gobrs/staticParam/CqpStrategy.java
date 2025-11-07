package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.engine.enums.OperationSystemEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Slf4j
@Service
public class CqpStrategy implements StaticStrategy{
    @Override
    public boolean checkParam(UserRequestContext userRequestContext, String staticKey,String staticVal) {
        Cparam cparam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);
        if (cparam == null || StringUtils.isBlank(cparam.getCqp()) || StringUtils.isBlank(staticVal)) {
            return false;
        }
        //例如：commonbusiness_rn#690  hotel_rn#659
        String[] cqpValues = cparam.getCqp().split("#");
        String[] staticValues = staticVal.split("#");
        try {
            return cqpValues.length == 2
                    && cqpValues.length == staticValues.length
                    && Objects.equals(cqpValues[0], staticValues[0])
                    && Integer.parseInt(cqpValues[1]) >= Integer.parseInt(staticValues[1]);
        } catch (Exception e) {
            log.error("cqp参数解析失败", e);
            QMonitor.recordOne("cqp_param_parse_error");
            return false;
        }
    }
}
