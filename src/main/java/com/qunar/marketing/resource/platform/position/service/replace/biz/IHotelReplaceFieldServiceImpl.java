package com.qunar.marketing.resource.platform.position.service.replace.biz;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.enums.BusinessTypeEnum;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceFiledDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.dubbo.common.URL;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.HashMap;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.URL_HY;

/**
 * 国际酒店素材替换
 * @author xiaokai.lin
 * @date 2024/5/29 10:29
 */
@Service
@Slf4j
public class IHotelReplaceFieldServiceImpl implements ReplaceFieldService {

    @QMapConfig(value = "resource_replace_content.properties", key = "ihotel_jump_url", defaultValue = "https://m.flight.qunar.com/shark/active/7c8585d505f95329a3d72f8d4392059b")
    private static String ihotelJumpUrl;

    @QMapConfig(value = "resource_replace_content.properties", key = "ihotel_city_url_map", defaultValue = "日本:Japan")
    private static Map<String, String> ihotelCityUrlMap;

    @Override
    public boolean support(String biz) {
        return BusinessTypeEnum.IHOTEL.name().equals(biz);
    }

    @Override
    public String replaceJumpUrl(ReplaceFiledDto replaceFiledDto) {
        log.info("IHotel replaceJumpUrl replaceFiledDto:{}", JsonUtils.toJson(replaceFiledDto));
        // 获取城市编码
        String cityName = replaceFiledDto.getUserIntention().getIntentionCity();
        String cityUrl = ihotelCityUrlMap.get(cityName);
        if (StringUtils.isBlank(cityUrl)) {
            QMonitor.recordOne("city_url_not_exist");
            return null;
        }
        // 构建跳转链接
        HashMap<String, String> param = Maps.newHashMap();
        param.put("cityName", cityName);
        param.put("cityUrl", cityUrl);
        param.put("bd_source", "shouyejingangwei2");
        String url = AsyncHttpUtil.getUrlAppendParams(ihotelJumpUrl, param);
        return URL_HY + URL.encode(url);
    }

    @Override
    public String replaceTopTitleUrlUrl(ReplaceFiledDto replaceFiledDto) {
        return null;
    }
}
