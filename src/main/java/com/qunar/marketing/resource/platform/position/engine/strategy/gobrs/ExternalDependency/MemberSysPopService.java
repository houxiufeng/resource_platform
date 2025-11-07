package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.qunar.marketing.resource.platform.api.invoker.MemberSysPopDqInvoker;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 会员系统判断是否弹框
 */
@Slf4j
@Service
public class MemberSysPopService implements ExternalDependencyService {

    @Resource
    private MemberSysPopDqInvoker memberSysPopDqInvoker;

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        return memberSysPopDqInvoker.showPop(strategyContext.getUserRequestContext().getUserName());
    }

}
