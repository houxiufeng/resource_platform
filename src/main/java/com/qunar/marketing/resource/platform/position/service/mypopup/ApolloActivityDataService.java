package com.qunar.marketing.resource.platform.position.service.mypopup;

import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import com.qunar.marketing.resource.platform.position.service.ingest.Ingestor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Map;

@Slf4j
@Service
public class ApolloActivityDataService extends AbstractPopupDataService{

    @Override
    public BasePopInfo getPopInfo(String userName, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo, Cparam cparam, BParam bparam) {
        String fromPage = CommonUtils.checkNotBlank(getFromParam(remoteServiceInfo, "fromPage"), "fromPage不能为空", "ApolloActivityDataService_fromPage_null");
        String activityCode = CommonUtils.checkNotBlank(getFromParam(remoteServiceInfo, "activityCode"), "activityCode不能为空", "ApolloActivityDataService_activityCode_null");
        Map<String, String> data =  remoteInvoker.getActivityInfo(userName, activityCode, fromPage, cparam);
        if (data == null || data.isEmpty()) {
            return null;
        }
        Ingestor<BasePopInfo, Map<String, String>> basePopInfoIngestor = getIngestor(remoteServiceInfo.getIngestor());
        return basePopInfoIngestor.ingestData(data, null, strategyContext, remoteServiceInfo);
    }

}
