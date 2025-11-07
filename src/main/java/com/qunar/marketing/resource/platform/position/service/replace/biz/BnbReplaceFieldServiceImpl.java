package com.qunar.marketing.resource.platform.position.service.replace.biz;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.invoker.AigcInvoker;
import com.qunar.marketing.resource.platform.position.config.BnbCityCodeConfig;
import com.qunar.marketing.resource.platform.position.config.ResourceReplaceContentConfig;
import com.qunar.marketing.resource.platform.position.enums.BusinessTypeEnum;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceFiledDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.common.URL;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.HashMap;

/**
 * @author yunhe.wei
 */
@Service
@Slf4j
public class BnbReplaceFieldServiceImpl implements ReplaceFieldService {

    @Resource
    private AigcInvoker aigcInvoker;

    @QMapConfig(value = "resource_replace_content.properties", key = "BNB_JUMP_URL", defaultValue = "qunarphone://react/open?hybridId=bnbrn&pageName=SearchList&initProps=%s")
    private static String BNB_JUMP_URL;

    @QMapConfig(value = "resource_replace_content.properties", key = "bnb_jump_url_param", defaultValue = "https://m.tujia.com/gongyu/?cityld=%s&cds=6_2506")
    private static String bnbJumpUrlParam;

    @QMapConfig(value = "resource_replace_content.properties", key = "BNB_AIGC_TOP_TITLE_URL_TIME", defaultValue = "2024-04-11")
    private static String BNB_AIGC_TOP_TITLE_URL_TIME;

    @QMapConfig(value = "resource_replace_content.properties", key = "BNB_AIGC_TOP_TITLE_URL_NICK_NAME", defaultValue = "魏云鹤")
    private static String BNB_AIGC_TOP_TITLE_URL_NICK_NAME;

    @QMapConfig(value = "resource_replace_content.properties", key = "BNB_AIGC_TOP_TITLE_URL_TEMPLATE_ID", defaultValue = "1")
    private static String BNB_AIGC_TOP_TITLE_URL_TEMPLATE_ID;

    @Override
    public boolean support(String biz) {
        return BusinessTypeEnum.BNB.name().equals(biz);
    }

    @Override
    public String replaceJumpUrl(ReplaceFiledDto replaceFiledDto) {
        log.info("bnb replaceJumpUrl replaceFiledDto:{}", JsonUtils.toJson(replaceFiledDto));
        // 获取城市编码
        String city = replaceFiledDto.getUserIntention().getIntentionCity();
        String code = BnbCityCodeConfig.getCode(city);
        if (StringUtils.isEmpty(code)) {
            QMonitor.recordOne("bnb_city_code_not_exist");
            return null;
        }
        // 构建跳转链接
        HashMap<String, Object> param = Maps.newHashMap();
        param.put("id", code);
        param.put("cityName", "");
        param.put("channelid", "150202");
        param.put("url", String.format(bnbJumpUrlParam, code));
        return String.format(BNB_JUMP_URL, URL.encode(JsonUtils.toJson(ImmutableMap.of("param", param))));
    }

    @Override
    public String replaceTopTitleUrlUrl(ReplaceFiledDto replaceFiledDto) {
        log.info("bnb replaceTopTitleUrlUrl replaceFiledDto:{}", JsonUtils.toJson(replaceFiledDto));
        ResourceReplaceContentConfig.ResourceReplace resourceReplace = ResourceReplaceContentConfig.getResourceReplace(replaceFiledDto.getResourceCode(), replaceFiledDto.getUserIntention().getIntentionBiz());
        if (resourceReplace == null) {
            return null;
        }
        String mainTitle = resourceReplace.getMainTitlePrefix() + replaceFiledDto.getUserIntention().getIntentionCity() + resourceReplace.getMainTitleSuffix();
        String subTitle = resourceReplace.getSubTitlePrefix() + resourceReplace.getSubTitleSuffix();
        AigcInvoker.AigcParam build = AigcInvoker.AigcParam.builder()
                .mainTitle(mainTitle)
                .subtitle(subTitle)
                .time(BNB_AIGC_TOP_TITLE_URL_TIME)
                .nickname(BNB_AIGC_TOP_TITLE_URL_NICK_NAME)
                .templateId(BNB_AIGC_TOP_TITLE_URL_TEMPLATE_ID)
                .build();
        return aigcInvoker.getImage(build);
    }
}
