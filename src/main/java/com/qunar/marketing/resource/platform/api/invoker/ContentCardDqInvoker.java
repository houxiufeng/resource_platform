package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.ContentCardParam;
import com.qunar.marketing.resource.platform.common.model.ContentCardResp;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
@DependsOn("invokerConfig")
public class ContentCardDqInvoker extends BaseDataQueryInvoker<List<ContentCardResp.CardItem>, Map<String, String>> {

    public static final String BPARAM = "bParam";
    public static final String CPARAM = "cParam";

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
     * 获取用户最大券金额请求url
     */

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        HashMap<String, String> param = Maps.newHashMap();
        param.put("c", params.get(CPARAM));
        // 构造b参
        ContentCardParam contentCardParam = JsonUtils.fromJson(params.get(BPARAM), ContentCardParam.class);
        contentCardParam.setImgWidth(contentCardImgWidth);
        contentCardParam.setImgHeight(contentCardImgHeight);
        param.put("b", JsonUtils.toJson(contentCardParam));
        return param;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public List<ContentCardResp.CardItem> parseResult(Map<String, String> params, String resp) throws Exception {
        ContentCardResp contentCardResp = JsonUtils.fromJson(resp, ContentCardResp.class);
        // 判断返回状态
        if (contentCardResp == null
                || contentCardResp.getBstatus() == null
                || contentCardResp.getBstatus().getCode() != 0) {
            log.error("get_content_card_resp_is_null, resp:{}", resp);
            QMonitor.recordOne("get_content_card_resp_is_null");
            return null;
        }
        // 判断返回数据
        ContentCardResp.CardData cardData = contentCardResp.getData();
        if (cardData == null || CollectionUtils.isEmpty(cardData.getCardItemList())) {
            log.error("get_content_card_data_is_null, resp:{}", resp);
            QMonitor.recordOne("get_content_card_data_is_null");
            return null;
        }
        return cardData.getCardItemList();
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        ContentCardParam contentCardParam = JsonUtils.fromJson(params.get(BPARAM), ContentCardParam.class);
        return Optional.ofNullable(contentCardParam).map(x -> String.format("%s_%s_%s", x.getJumpCity(), x.getRankType(), x.getRankListName())).orElse("");
    }


    public List<ContentCardResp.CardItem> getContentCard(String cParam, String bParam) {
        ContentCardParam contentCardParam = JsonUtils.fromJson(bParam, ContentCardParam.class);
        if (contentCardParam == null) {
            log.error("get_content_card_bparam_is_null, bParam:{}", bParam);
            QMonitor.recordOne("get_content_card_bparam_is_null");
            return null;
        }
        Map<String, String> params = Maps.newHashMap();
        params.put(CPARAM, cParam);
        params.put(BPARAM, bParam);
        return query(params);
    }


}
