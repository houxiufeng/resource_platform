package com.qunar.marketing.resource.platform.api.invoker;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.qunar.market.util.JsonUtils;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * @Author huihui.yan
 * @Date 2024/10/29
 * @Description
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class LocationCityDqInvoker extends BaseDataQueryInvoker<LocationCityDqInvoker.Address, Map<String, String>> {

    private static String LONGITUDE = "longitude";
    private static String LATITUDE = "latitude";

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return params;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public Address parseResult(Map<String, String> params, String response) throws Exception {
        LocationCityDqInvoker.AddressResponse addressResponse = JsonUtils.fromJson(response, LocationCityDqInvoker.AddressResponse.class);
        if (addressResponse == null || addressResponse.getStatus() == null || addressResponse.getStatus().getCode() != 0) {
            return null;
        }
        return addressResponse.getData();
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("%s_%s", params.get(LONGITUDE), params.get(LATITUDE));
    }

//     *无线公共定位接口 根据经纬度查询城市定位
//     * @param longitude 经度
//     * @param latitude  维度
//     * @param type      使用坐标的类型，百度为1  谷歌为2  gps为3
//     * @param from      传一个代表业务线类型的关键词（尽量简短）
//     * @param level     1代表只返回city
//     * @param appCode   调用方的appcode
//     * @return 城市信息
    public Address getLocation(double longitude, double latitude, int type, String from, int level, String appCode) {
        Map<String, String> params = new HashMap<>();
        params.put(LONGITUDE, String.valueOf(longitude));
        params.put(LATITUDE, String.valueOf(latitude));
        params.put("type", String.valueOf(type));
        params.put("from", from);
        params.put("level", String.valueOf(level));
        params.put("appCode", String.valueOf(appCode));
        return query(params);
    }

    @Data
    public static class AddressResponse {

        private Status status;
        private Address data;
    }

    @Data
    private static class Status {
        private int code;
        private String message;
    }

    @Data
    public static class Address {
        private String address;

        @JsonProperty("address_detail")
        private AddressDetail addressDetail;

    }

    @Data
    public static class AddressDetail {
        private String province;
        private String city;
        private String street;
        private String district;
        @JsonProperty("street_number")
        private String streetNumber;
    }
}
