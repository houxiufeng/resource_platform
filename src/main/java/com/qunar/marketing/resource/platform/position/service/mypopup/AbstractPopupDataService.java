package com.qunar.marketing.resource.platform.position.service.mypopup;

import com.qunar.marketing.resource.platform.common.invoker.RemoteInvoker;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.service.ingest.Ingestor;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Optional;

public abstract class AbstractPopupDataService implements PopupDataService {
    @Resource
    RemoteInvoker remoteInvoker;
    @Resource
    private Map<String, Ingestor> ingestorMap;

    public Ingestor getIngestor(String ingestorName) {
        CommonUtils.checkNotBlank(ingestorName, "ingestName不能为空", "ingestName_null");
        return CommonUtils.checkNotNull(ingestorMap.get(ingestorName), "ingestor不存在", ingestorName + "_ingestor_not_exist");
    }

    public String getFromParam(RemoteServiceInfo remoteServiceInfo, String key) {
        return Optional.ofNullable(remoteServiceInfo.getParams()).map(x -> x.getString(key)).orElse(null);
    }
}
