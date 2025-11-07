package com.qunar.marketing.resource.platform.position.service;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.data.user.api.bean.UserTagInfo;
import com.qunar.flight.data.user.api.bean.UserTagParams;
import com.qunar.flight.data.user.api.bean.UserTagVO;
import com.qunar.flight.data.user.api.service.IUserTagService;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
import java.util.TreeMap;

/**
 * Created by @author qiaowei.wu on 2018/11/6 0006.
 *
 *  key：城市中文名
 *  columnNames：city_nearby_airport
 *  数据不是有序的
 *
 *  0-宁波-1.0-121.08-28.38-121.56-29.88-173.0:
 *  1-杭州-1.0-121.08-28.38-120.16-30.28-230.0
 *  推荐排名-机场城市名-推荐星级-本城市经度-本城市纬度-临近机场城市经度-临近机场城市纬度-城市间距离:
 *  推荐排名-机场城市名-推荐星级-本城市经度-本城市纬度-临近机场城市经度-临近机场城市纬度-城市间距离
 *
 *  eg:
 {
    "ret": true,
    "errmsg": "操作成功",
    "errcode": 0,
    "userTagInfo": {
        "userTagMap": ["java.util.HashMap",
        {
            "city_nearby_airport": "0-宁波-1.0-121.08-28.38-121.56-29.88-173.0:1-杭州-1.0-121.08-28.38-120.16-30.28-230.0"
        }]
    }
 }
 *
 * @author qiaowei.wu
 */
@Service
@Slf4j
public class QZeroCityAirportService {
    @DubboReference(version = "1.0.0", registry = "tag", id = "iUserTagService", check = false, timeout = 500, cluster = "failfast")
    private IUserTagService iUserTagService;

    private static final String city_nearby_airport = "city_nearby_airport";

    public String getSuggestCityName(String cityName){
        if (StringUtils.isBlank(cityName)) {
            return null;
        }
        long start = System.currentTimeMillis();
        try {
            UserTagParams userTagParams = new UserTagParams();
            userTagParams.setKey(cityName);
            userTagParams.setColumnNames(Lists.newArrayList(city_nearby_airport));

            UserTagVO userTagVO = iUserTagService.fetchUserTag(userTagParams);
            log.info("getSuggestCityName userTagParams:{}, userTagVO:{}", JsonUtils.toJson(userTagParams), JsonUtils.toJson(userTagVO));
            if (userTagVO == null || userTagVO.getUserTagInfo() == null) {
                QMonitor.recordOne("iUserTagService.fetchUserTag_null");
                return null;
            }
            UserTagInfo userTagInfo = userTagVO.getUserTagInfo();
            Map<String,String> userTagMap = userTagInfo.getUserTagMap();
            if (userTagMap == null) {
                return null;
            }
            String ret = userTagMap.get(city_nearby_airport);
            if (StringUtils.isBlank(ret)) {
                return null;
            }
            TreeMap<String,String[]> treeMap = Maps.newTreeMap();
            String[] oneSuggests = StringUtils.split(ret, ":");
            //根据返回数据，解析出来推荐的城市，含义可以参考上面注释
            for (String one : oneSuggests) {
                String[] split = StringUtils.split(one, "-");
                if (split.length >= 2) {
                    treeMap.put(split[0],split);
                }
            }
            Map.Entry<String, String[]> entry = treeMap.firstEntry();
            if (entry != null) {
                return entry.getValue()[1];
            }
        } catch (Exception e) {
            log.error("iUserTagService.fetchUserTag_exception, cityName:{}", cityName, e);
            QMonitor.recordOne("iUserTagService.fetchUserTag_exception");
        } finally {
            QMonitor.recordQuantile("getSuggestCityName", System.currentTimeMillis() - start);
        }
        return null;
    }

}
