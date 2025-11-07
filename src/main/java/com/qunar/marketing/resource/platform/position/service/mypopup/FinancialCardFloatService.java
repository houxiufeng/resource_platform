package com.qunar.marketing.resource.platform.position.service.mypopup;

import com.qunar.marketing.resource.platform.api.invoker.QunarFloatRemindDqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.model.FinancialCardPopVo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import com.qunar.marketing.resource.platform.position.service.ingest.Ingestor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Slf4j
@Service
public class FinancialCardFloatService extends AbstractPopupDataService {

    @Resource
    private QunarFloatRemindDqInvoker qunarFloatRemindInvoker;


    @Override
    public BasePopInfo getPopInfo(String userName, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo, Cparam cparam, BParam bparam) {
        FinancialCardPopVo financialCardPopData = qunarFloatRemindInvoker.queryFinancialCardFloat(cparam);
        if (financialCardPopData == null) {
            return null;
        }

        Ingestor<BasePopInfo, FinancialCardPopVo> basePopInfoIngestor = getIngestor(remoteServiceInfo.getIngestor());
        return basePopInfoIngestor.ingestData(financialCardPopData, null, strategyContext, remoteServiceInfo);
    }

}
