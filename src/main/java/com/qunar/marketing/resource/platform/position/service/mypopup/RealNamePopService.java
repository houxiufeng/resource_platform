package com.qunar.marketing.resource.platform.position.service.mypopup;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.api.invoker.UserInfoDqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.model.RealNameVo;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class RealNamePopService extends AbstractPopupDataService {

    @Resource
    private UserInfoDqInvoker userInfoDqInvoker;

    @Override
    public BasePopInfo getPopInfo(String userName, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo, Cparam cparam, BParam bparam) throws ServiceException {
        String userId = strategyContext.getUserRequestContext().getUserId();
        if (StringUtils.isBlank(userId)) {
            log.error("RealNamePopService userId is null");
            QMonitor.recordOne("RealNamePopService_userId_null");
            throw new ServiceException(ErrorEnum.USER_ID_EMPTY.getCode(), ErrorEnum.USER_ID_EMPTY.getMessage());
        }

        RealNameVo realNameVo = userInfoDqInvoker.queryUserRealNameInfo(userId);
        boolean pass = Optional.ofNullable(realNameVo).map(RealNameVo::getRealAuthRank).map(rank -> rank < 2).orElse(false);
        if (!pass) {
            return null;
        }
        PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain();
        String contentConfig = promoteActivityStrategyHistoryDomain.getContentConfig();
        List<JSONObject> jsonList = JsonUtils.fromJson(contentConfig, JsonUtils.buildCollectionType(List.class, JSONObject.class));
        if (CollectionUtils.isEmpty(jsonList)) {
            return null;
        }
        return buildPopInfo(jsonList.get(0));
    }

    public BasePopInfo buildPopInfo(JSONObject json) {
        BasePopInfo hotelTaskPopVo = new BasePopInfo();
        hotelTaskPopVo.setPopType(1);
        hotelTaskPopVo.setImageUrl(json.getString("imageUrl"));
        hotelTaskPopVo.setJumpUrl(json.getString("jumpUrl"));
        hotelTaskPopVo.setActivityId("verification");
        hotelTaskPopVo.setBusinessType("finance");
        return hotelTaskPopVo;
    }


}
