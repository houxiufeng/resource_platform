package com.qunar.marketing.resource.platform.position.service.replace.biz;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.invoker.AigcInvoker;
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

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.URL_HY;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.URL_SUFFIX;

/**
 * @author yunhe.wei
 */
@Service
@Slf4j
public class TrainReplaceFieldServiceImpl implements ReplaceFieldService {

    @Resource
    private AigcInvoker aigcInvoker;

    @QMapConfig(value = "resource_replace_content.properties", key = "TRAIN_JUMP_URL", defaultValue = "https://m.flight.qunar.com/shark/active/b56dda0b37823562fda79e8567f8acb6?endStation=%s&hybridid=train_sino_hy&bd_source=shouyejingangwei")
    private static String TRAIN_JUMP_URL;

    @QMapConfig(value = "resource_replace_content.properties", key = "TRAIN_AIGC_TOP_TITLE_URL_TIME", defaultValue = "2024-04-11")
    private static String TRAIN_AIGC_TOP_TITLE_URL_TIME;

    @QMapConfig(value = "resource_replace_content.properties", key = "TRAIN_AIGC_TOP_TITLE_URL_NICK_NAME", defaultValue = "魏云鹤")
    private static String TRAIN_AIGC_TOP_TITLE_URL_NICK_NAME;

    @QMapConfig(value = "resource_replace_content.properties", key = "TRAIN_AIGC_TOP_TITLE_URL_TEMPLATE_ID", defaultValue = "1")
    private static String TRAIN_AIGC_TOP_TITLE_URL_TEMPLATE_ID;

    @Override
    public boolean support(String biz) {
        return BusinessTypeEnum.TRAIN.name().equals(biz);
    }

    @Override
    public String replaceJumpUrl(ReplaceFiledDto replaceFiledDto) {
        log.info("Train replaceJumpUrl replaceFiledDto:{}", JsonUtils.toJson(replaceFiledDto));
        String intentionCity = replaceFiledDto.getUserIntention().getIntentionCity();
        String url = String.format(TRAIN_JUMP_URL,  intentionCity);
        return URL_HY + URL.encode(url) + URL_SUFFIX;
    }

    @Override
    public String replaceTopTitleUrlUrl(ReplaceFiledDto replaceFiledDto) {
        log.info("Train replaceTopTitleUrlUrl replaceFiledDto:{}", JsonUtils.toJson(replaceFiledDto));
        if (StringUtils.isBlank(replaceFiledDto.getUserIntention().getFromCity())) {
            return null;
        }
        ResourceReplaceContentConfig.ResourceReplace resourceReplace = ResourceReplaceContentConfig.getResourceReplace(replaceFiledDto.getResourceCode(), replaceFiledDto.getUserIntention().getIntentionBiz());
        if (resourceReplace == null) {
            return null;
        }
        String mainTitle = resourceReplace.getMainTitlePrefix() + replaceFiledDto.getUserIntention().getIntentionCity() + resourceReplace.getMainTitleSuffix();
        String subTitle = resourceReplace.getSubTitlePrefix() + resourceReplace.getSubTitleSuffix();
        AigcInvoker.AigcParam build = AigcInvoker.AigcParam.builder()
                .mainTitle(mainTitle)
                .subtitle(subTitle)
                .time(TRAIN_AIGC_TOP_TITLE_URL_TIME)
                .nickname(TRAIN_AIGC_TOP_TITLE_URL_NICK_NAME)
                .templateId(TRAIN_AIGC_TOP_TITLE_URL_TEMPLATE_ID)
                .build();
        return aigcInvoker.getImage(build);
    }
}
