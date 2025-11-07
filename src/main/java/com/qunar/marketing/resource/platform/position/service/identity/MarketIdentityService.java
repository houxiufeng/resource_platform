package com.qunar.marketing.resource.platform.position.service.identity;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.IdentityDqInvoker;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import lombok.SneakyThrows;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.COMMA_JOINER;
import static com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.IdentityStrategy.ORDINARY_USER_LIST;

/**
 * 调用市场身份接口
 *
 * @author xiaokai.lin
 * @date 2024/11/22 16:34
 */
@Service
public class MarketIdentityService implements BaseIdentityService {

    @Resource
    private IdentityDqInvoker identityDqInvoker;


    @SneakyThrows
    @Override
    public List<String> checkIdentity(PositionStrategyContext strategyParam, List<String> inputIdentities) {
        // 校验请求参数
        String userName = strategyParam.getUserRequestContext().getUserName();
        if (CollectionUtils.isEmpty(inputIdentities) || StringUtils.isBlank(userName)) {
            QMonitor.recordOne("market_identity_check_param_null");
            return ORDINARY_USER_LIST;
        }
        String identityValue = COMMA_JOINER.join(inputIdentities);
        List<String> identity = identityDqInvoker.getIdentity(userName, identityValue);
        return CollectionUtils.isNotEmpty(identity) ? identity : ORDINARY_USER_LIST;
    }


    @Override
    public List<String> checkIdentity(RuleContext ruleContext, List<String> inputIdentities) {
        // 校验请求参数
        String userName = ruleContext.getReqContext().getUserName();
        if (CollectionUtils.isEmpty(inputIdentities) || StringUtils.isBlank(userName)) {
            QMonitor.recordOne("market_identity_check_param_null");
            return ORDINARY_USER_LIST;
        }
        String identityValue = COMMA_JOINER.join(inputIdentities);
        List<String> identity = identityDqInvoker.getIdentity(userName, identityValue);
        return CollectionUtils.isNotEmpty(identity) ? identity : ORDINARY_USER_LIST;
    }


}
