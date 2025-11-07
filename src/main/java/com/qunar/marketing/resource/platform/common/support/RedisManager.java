package com.qunar.marketing.resource.platform.common.support;

import com.qunar.redis.storage.Sedis3;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class RedisManager {


    @Resource(name = "resourcePlatformRedis")
    private Sedis3 resourcePlatformRedis;

    public String setex(String key, int seconds, String value) {
        return resourcePlatformRedis.setex(key, seconds, value);
    }

    public String set(String key, String value) {
        return resourcePlatformRedis.set(key, value);
    }

    public Long incr(String key) {
        return resourcePlatformRedis.incr(key);
    }

    public Long expire(String key, int seconds) {
        return resourcePlatformRedis.expire(key, seconds);
    }

    public String get(String key) {
        return resourcePlatformRedis.get(key);
    }

    public Boolean exists(String key) {
        return resourcePlatformRedis.exists(key);
    }

    public Long del(String key) {
        return resourcePlatformRedis.del(key);
    }

    public Sedis3 getSedis3() {
        return resourcePlatformRedis;
    }

    public String hmset(String key, Map<String, String> value) {
        return resourcePlatformRedis.hmset(key, value);
    }

    public List<String> hmget(String key, String... fields) {
        return resourcePlatformRedis.hmget(key, fields);
    }

    public void saveCountRedis(String key, int expire) {
        if (exists(key)) {
            incr(key);
            return;
        }
        incr(key);
        expire(key, expire);
    }

    public Long lPush(String key, String value) {
        return resourcePlatformRedis.lpush(key, value);
    }

    public String lIndex(String key) {
        return resourcePlatformRedis.lindex(key, -1);
    }

}
