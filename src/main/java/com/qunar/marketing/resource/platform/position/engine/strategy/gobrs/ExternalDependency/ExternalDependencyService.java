package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import qunar.tc.ordercenter.api.exception.ServiceException;

/**
 * @author yunhe.wei
 */
public interface ExternalDependencyService {

    /**
     * 外部依赖检验
     */
    Boolean isCheck(PositionStrategyContext strategyContext);

    /**
     * 替换素材或者跳转链接
     */
    default void process(PositionStrategyContext strategyContext) throws ServiceException {}

}
