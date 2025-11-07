package com.qunar.marketing.resource.platform.position.model;

import com.qunar.market.http.RequestMethodEnum;
import lombok.Data;
@Data
public class InvokerInfo {
    private RequestMethodEnum method;
    private String url;
    private String monitor;
    private Long timeOut;
    private Boolean useCache;
    //设置缓存容器的初始容量, 默认16
    private Integer initialCapacity;
    //设置缓存最大容量为maxSize，超过maxSize之后就会按照LRU最近虽少使用算法来移除缓存项
    private Integer maxSize;
    //设置写缓存后n秒钟过期
    private Integer expireTime;
    private String invoker;

}
