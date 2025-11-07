package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.qunar.marketing.resource.platform.api.invoker.PopupLimitDqInvoker;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.tc.ordercenter.api.exception.ServiceException;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;

@Slf4j
@Service
public class RemotePopControlService implements ExternalDependencyService {

    @Resource
    private PopupLimitDqInvoker popupLimitInvoker;
    @QMapConfig(value = "resource.properties", key = "popPage", defaultValue = "mine")
    private static String popPage;

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        return !popupLimitInvoker.queryPopupLimit(strategyContext.getUserRequestContext().getUid(), popPage);
    }

    @Override
    public void process(PositionStrategyContext strategyContext) throws ServiceException {
        PositionStrategyContext.RemotePopControl remotePopControl = PositionStrategyContext.RemotePopControl.builder()
                .pop(strategyContext.getConfigInfo().getPromoteActivityHistoryDomain().getCode())
                .page(popPage)
                .userName(strategyContext.getUserRequestContext().getUid())
                .build();
        strategyContext.getResultInfo().setRemotePopControl(remotePopControl);
    }

}
