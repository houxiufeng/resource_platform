package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.http.RequestMethodEnum;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.config.InvokerConfig;
import com.qunar.marketing.resource.platform.position.model.InvokerInfo;
import joptsimple.internal.Strings;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.PostConstruct;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static com.qunar.market.http.AsyncHttpUtil.getUrlAppendParams;

/**
 *
 * @param <T> 返回值类型
 * @param <P> 入参类型
 */
@Slf4j
public abstract class BaseDataQueryInvoker<T, P> {

    protected Cache<String, Optional<T>> cache;

    @PostConstruct
    private void init() {
        InvokerInfo invokerInfo = InvokerConfig.getInvokerInfoByKey(this.getClass().getSimpleName());
        this.cache = CacheBuilder.newBuilder()
                //设置缓存容器的初始容量, 默认16
                .initialCapacity(invokerInfo.getInitialCapacity())
                //设置缓存最大容量为x，超过x之后就会按照LRU最近虽少使用算法来移除缓存项
                .maximumSize(invokerInfo.getMaxSize())
                //设置写缓存后n秒钟过期
                .expireAfterWrite(invokerInfo.getExpireTime(), TimeUnit.SECONDS)
                .build();
    }

    public T call(P params, InvokerInfo invokerInfo) {
        String response = Strings.EMPTY;
        long start = System.currentTimeMillis();
        try {
            if (invokerInfo.getMethod() == RequestMethodEnum.GET) {
                response = AsyncHttpUtil.syncGet(getUrlAppendParams(invokerInfo.getUrl(), buildParamToMap(params)), buildHead(params), invokerInfo.getMonitor(), invokerInfo.getTimeOut());
            } else if (invokerInfo.getMethod() == RequestMethodEnum.POST_FOR_FORM) {
                response = AsyncHttpUtil.syncPostForForm(invokerInfo.getUrl(), buildParamToMap(params), buildHead(params), invokerInfo.getMonitor(), invokerInfo.getTimeOut());
            } else if (invokerInfo.getMethod() == RequestMethodEnum.POST_FOR_JSON) {
                response = AsyncHttpUtil.syncPostForJson(invokerInfo.getUrl(), buildParamToJson(params), buildHead(params), invokerInfo.getMonitor(), invokerInfo.getTimeOut());
            } else {
                log.error("invokerInfo配置异常={}", JsonUtils.toJson(invokerInfo));
                QMonitor.recordOne("invokerInfo_error");
            }
            if (StringUtils.isBlank(response)) {
                log.error("invoke_response_null, invoker={}, url={}, params={}", invokerInfo.getInvoker(), invokerInfo.getUrl(), JsonUtils.toJson(params));
                QMonitor.recordOne("invoker_response_blank", ImmutableMap.of("invoker",invokerInfo.getInvoker()));
                return null;
            }
            T result = parseResult(params, response);
            if (result == null) {
                log.info("invoke_parseResult_null, invoker={}, url={}, params={}", invokerInfo.getInvoker(), invokerInfo.getUrl(), JsonUtils.toJson(params));
                QMonitor.recordOne("invoke_parseResult_null", ImmutableMap.of("invoker",invokerInfo.getInvoker()));
                return null;
            }
            QMonitor.recordOne("invoke_success", ImmutableMap.of("invoker", invokerInfo.getInvoker()));
            return result;
        } catch (Exception e) {
            log.error("invoke_error, url={}, params={}, response={}", invokerInfo.getUrl(), JsonUtils.toJson(params), response, e);
            QMonitor.recordOne("invoke_error", ImmutableMap.of("invoker", invokerInfo.getInvoker()));
        } finally {
            QMonitor.recordQuantile("invoke_total", System.currentTimeMillis() - start, ImmutableMap.of("invoker", invokerInfo.getInvoker()));
        }
        return null;
    };

    public T query(P params) {
        if (params == null) {
            return null;
        }
        InvokerInfo invokerInfo = InvokerConfig.getInvokerInfoByKey(this.getClass().getSimpleName());
        long start = System.currentTimeMillis();
        String cacheKey = null;
        try {
            if (!Objects.equals(invokerInfo.getUseCache(), true)) {
                return call(params, invokerInfo);
            }
            cacheKey = CommonUtils.checkNotNull(getCacheKey(params),String.format("cacheKey_null:%s", invokerInfo.getInvoker()), "cacheKey_null_" + invokerInfo.getInvoker());
            T result = cache.get(cacheKey, () -> Optional.ofNullable(call(params, invokerInfo))).orElse(null);
            log.info("invoker_cache_result: url:{}, result:{}", invokerInfo.getUrl(), JsonUtils.toJson(result));
            return result;
        } catch (Exception e) {
            log.error("invoke_cache_error, invoker={}, url={}, key={}", invokerInfo.getInvoker(), invokerInfo.getUrl(), JsonUtils.toJson(cacheKey), e);
            QMonitor.recordOne("invoke_cache_error");
            return null;
        } finally {
            QMonitor.recordQuantile("data_query_invoker", System.currentTimeMillis() - start, ImmutableMap.of("invoker", invokerInfo.getInvoker()));
        }
    }

    public abstract Map<String, String> buildParamToMap(P params) throws Exception;

    public Map<String, String> buildHead(P params) throws Exception {
        return null;
    };

    public abstract String buildParamToJson(P params) throws Exception;

    public abstract T parseResult(P params, String response) throws Exception;

    public abstract String getCacheKey(P params);

}
