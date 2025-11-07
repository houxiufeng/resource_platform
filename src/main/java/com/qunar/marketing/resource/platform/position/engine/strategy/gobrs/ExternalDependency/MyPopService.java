package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.config.RemoteServiceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import com.qunar.marketing.resource.platform.position.service.mypopup.PopupDataService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class MyPopService implements ExternalDependencyService {

    @Autowired
    private Map<String, PopupDataService> popupDataServiceMap;

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        // 获取用户信息
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        String userName = userRequestContext.getUserName();
        BParam bParam = Optional.ofNullable(strategyContext.getUserRequestContext().getBParam()).map(s -> JsonUtils.fromJson(s, BParam.class)).orElse(null);
        Cparam cparam = Optional.ofNullable(strategyContext.getUserRequestContext().getCParam()).map(s -> JsonUtils.fromJson(s, Cparam.class)).orElse(null);
        CommonUtils.checkNotNull(bParam, "bParam is null", "myPop_bParam_null");
        CommonUtils.checkNotNull(cparam, "cparam is null", "myPop_cParam_null");
        PromoteActivityHistoryDomain promoteActivityHistoryDomain = strategyContext.getConfigInfo().getPromoteActivityHistoryDomain();
        RemoteServiceInfo remoteServiceInfo = RemoteServiceConfig.findRemoteServiceInfo(promoteActivityHistoryDomain.getResourceCode(), promoteActivityHistoryDomain.getCode());
        if (remoteServiceInfo == null) {
            log.error("check_remoteServiceInfo_null, userName:{}", userName);
            QMonitor.recordOne("check_remoteServiceInfo_null");
            return false;
        }
        try {
            PopupDataService popupDataService = popupDataServiceMap.get(remoteServiceInfo.getServiceName());
            if (popupDataService == null) {
                log.error("获取服务为空, serviceName:{}", remoteServiceInfo.getServiceName());
                QMonitor.recordOne("popupDataService_null");
                return false;
            }
            BasePopInfo popInfo = popupDataService.getPopInfo(userName, strategyContext, remoteServiceInfo, cparam, bParam);
            if (popInfo == null) {
                return false;
            }
            popInfo.setResourceActivityCode(promoteActivityHistoryDomain.getCode());
            strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain().setContentConfig(JsonUtils.toJson(Lists.newArrayList(popInfo)));
        } catch (Exception e) {
            log.error("获取popInfo失败", e);
            QMonitor.recordOne("myPop_getPopInfo_error");
            return false;
        }
        return true;
    }
}
