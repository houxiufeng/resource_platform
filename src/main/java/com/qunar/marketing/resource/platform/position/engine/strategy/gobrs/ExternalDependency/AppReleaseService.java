package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.unceter.release.client.ReleaseClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

/**
 * 判断是否发版，例如，用在我的弹框上，发版的时候不让弹
 */
@Slf4j
@Service
public class AppReleaseService implements ExternalDependencyService {

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        Cparam cparam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);
        BParam bparam = JsonUtils.fromJson(userRequestContext.getBParam(), BParam.class);
        if (cparam == null || bparam == null) {
            return false;
        }
        boolean result = ReleaseClient.queryIsRelease(cparam.getVid(), cparam.getPid(), bparam.getRcid());
        log.info("AppReleaseService vid:{}, pid:{}, rcid:{}, result:{}", cparam.getVid(), cparam.getPid(), bparam.getRcid(), result);
        return !result;
    }

}
