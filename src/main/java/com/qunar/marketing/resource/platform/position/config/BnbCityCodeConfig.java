package com.qunar.marketing.resource.platform.position.config;

import com.qunar.market.util.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfig;

import java.util.Map;

/**
 * @Author zichengc.li
 * @Date 2024/1/19 11:30
 * @Description 随机素材库
 */
@Slf4j
@Component
public class BnbCityCodeConfig {


    private static Map<String, String> bnbCityCodeMap;

    @QConfig("bnb_code_mapping.json")
    private void onChange(String json) {
        Map<String, String> map = JsonUtils.fromJson(json, Map.class);
        bnbCityCodeMap = map;
    }


    public static String getCode(String city) {

        String s = bnbCityCodeMap.get(city);
        if (StringUtils.isEmpty(s)) {
            s = bnbCityCodeMap.get(city + "市");
        }
        if (StringUtils.isEmpty(s)) {
            s = bnbCityCodeMap.get(city + "县");
        }
        return s;
    }

}
