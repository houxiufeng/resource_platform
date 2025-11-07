package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.ContentCardParam;
import com.qunar.marketing.resource.platform.common.model.ContentCardResp;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 *
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class ThemeCardDqInvoker extends BaseDataQueryInvoker<ContentCardResp.CardItem, Map<String, String>> {

    /**
     * 内容卡片图片宽度
     */
    @QMapConfig(value = "invoker.properties", key = "content_card_img_width", defaultValue = "234")
    private static String contentCardImgWidth;

    /**
     * 内容卡片图片高度
     */
    @QMapConfig(value = "invoker.properties", key = "content_card_img_height", defaultValue = "300")
    private static String contentCardImgHeight;

    /**
     * 0:对应ticket（趣玩榜）   1:对应hotel（趣住榜）
     */
    @QMapConfig(value = "position.properties", key = "content_card_invoker_theme_biz_map", defaultValue = "TICKET:0;HOTEL:1")
    public static Map<String, String> bizMap;

    public static final String BPARAM = "bParam";

    public static final String CPARAM = "cParam";

    public static final String BUCKET = "bucket";

    public static final String THEME = "theme";

    public static final String CITY = "city";

    public static final String BIZ = "biz";

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        HashMap<String, String> requestParamMap = Maps.newHashMap();
        ContentCardParam contentCardParam = JsonUtils.fromJson(params.get(BPARAM), ContentCardParam.class);
        String biz = params.get(BIZ);
        if (StringUtils.isNotBlank(biz)) {
            contentCardParam.setRankType(bizMap.get(biz));
        }
        contentCardParam.setAbTestBucket(params.get(BUCKET));
        contentCardParam.setRankListName(params.get(THEME));
        contentCardParam.setImgWidth(contentCardImgWidth);
        contentCardParam.setImgHeight(contentCardImgHeight);
        contentCardParam.setJumpCity(params.get(CITY));
        requestParamMap.put("c", params.get(CPARAM));
        requestParamMap.put("b", JsonUtils.toJson(contentCardParam));
        return requestParamMap;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public ContentCardResp.CardItem parseResult(Map<String, String> params, String response) throws Exception {
        ContentCardResp contentCardResp = JsonUtils.fromJson(response, ContentCardResp.class);
        if (Objects.isNull(contentCardResp) || Objects.isNull(contentCardResp.getData()) || CollectionUtils.isEmpty(contentCardResp.getData().getCardItemList())) {
            log.info("get_content_card_theme_response_parse_fail,  params={}, response={}", JsonUtils.toJson(params), response);
            QMonitor.recordOne("get_content_card_theme_response_parse_fail");
            return null;
        }

        return contentCardResp.getData().getCardItemList().get(0);
    }


    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("%s_%s_%s_%s", params.get(THEME), params.get(CITY), params.get(BIZ), params.get(BUCKET));
    }

    public ContentCardResp.CardItem getThemeCardItem(String theme, String city, String biz, String bucket, UserRequestContext userRequestContext) {
        if (StringUtils.isAnyBlank(theme, biz)) {
            return null;
        }
        Map<String, String> params = new HashMap<>();
        params.put(THEME, theme);
        params.put(CITY, city);
        params.put(BIZ, biz);
        params.put(BUCKET, bucket);
        params.put(CPARAM, userRequestContext.getCParam());
        params.put(BPARAM, userRequestContext.getBParam());
        return query(params);
    }
}
