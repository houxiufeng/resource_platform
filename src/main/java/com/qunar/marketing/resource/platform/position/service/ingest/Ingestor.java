package com.qunar.marketing.resource.platform.position.service.ingest;

import com.alibaba.fastjson.JSONObject;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;

public interface Ingestor<T,R> {
    default T ingestData(R bean, String destination, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo){
        return null;
    };

    //T:返回值, R:远程获取的值， model:用户定义的模型值
    default T ingestData(R bean, JSONObject model){
        return null;
    };

}
