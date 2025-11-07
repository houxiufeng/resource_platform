package com.qunar.marketing.resource.platform.position.service.mypopup;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;

public interface PopupDataService {

    BasePopInfo getPopInfo(String userName, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo, Cparam cparam, BParam bparam) throws ServiceException;
}
