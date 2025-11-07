package com.qunar.marketing.resource.platform.position.service.identity;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.SocialMediaDqInvoker;
import com.qunar.marketing.resource.platform.common.model.resp.SocialMediaResp;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.position.config.IdentityStrategyConfig;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.IdentityStrategy.ORDINARY_USER_LIST;

/**
 * 公共社媒身份
 *
 * @author xiaokai.lin
 * @date 2024/11/22 16:35
 */
@Slf4j
@Service
public class SocialMediaIdentityService implements BaseIdentityService {

    @Resource
    private SocialMediaDqInvoker socialMediaDqInvoker;

    @Override
    public List<String> checkIdentity(PositionStrategyContext strategyParam, List<String> inputIdentities) {
        // 校验返回值
        String userName = strategyParam.getUserRequestContext().getUserName();
        SocialMediaResp.IdentityData associationIdentity = socialMediaDqInvoker.getSocialMedia(userName);
        if (associationIdentity == null || StringUtils.isBlank(associationIdentity.getIdentity()) || StringUtils.isBlank(associationIdentity.getJumpUrl())) {
            log.info("association_identity_check_failed, un:{}", userName);
            QMonitor.recordOne("association_identity_check_failed");
            return ORDINARY_USER_LIST;
        }
        // 设置上下文
        PositionStrategyContext.ResultInfo resultInfo = strategyParam.getResultInfo();
        resultInfo.setInterfaceCallResult(associationIdentity.getJumpUrl());
        String identity = IdentityStrategyConfig.identityEnumMap.get(associationIdentity.getIdentity());
        return Optional.ofNullable(identity).map(List::of).orElse(ORDINARY_USER_LIST);
    }

    @Override
    public List<String> checkIdentity(RuleContext ruleContext, List<String> inputIdentities) {
        // 校验返回值
        String userName = ruleContext.getReqContext().getUserName();
        SocialMediaResp.IdentityData associationIdentity = socialMediaDqInvoker.getSocialMedia(userName);
        if (associationIdentity == null || StringUtils.isBlank(associationIdentity.getIdentity()) || StringUtils.isBlank(associationIdentity.getJumpUrl())) {
            log.info("association_identity_check_failed, un:{}", userName);
            QMonitor.recordOne("association_identity_check_failed");
            return ORDINARY_USER_LIST;
        }
        // 设置上下文
        ruleContext.getResourceContext().setInterfaceCallResult(associationIdentity.getJumpUrl());
        String identity = IdentityStrategyConfig.identityEnumMap.get(associationIdentity.getIdentity());
        return Optional.ofNullable(identity).map(List::of).orElse(ORDINARY_USER_LIST);
    }
}
