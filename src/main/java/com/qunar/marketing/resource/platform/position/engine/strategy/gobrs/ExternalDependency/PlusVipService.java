package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.qunar.marketing.resource.platform.api.invoker.PlusVipDqInvoker;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 是否付费会员
 */
@Slf4j
@Service
public class PlusVipService implements ExternalDependencyService {

    @Resource
    private PlusVipDqInvoker plusVipDqInvoker;

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        String userName = strategyContext.getUserRequestContext().getUserName();
        List<PlusVipDqInvoker.VipUserInfo> vipUserInfos = plusVipDqInvoker.queryVipUserInfoList(userName);
        if (vipUserInfos == null || vipUserInfos.isEmpty()) {
            return false;
        }
        return true;
    }

}
