package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.ThemeCardDqInvoker;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.invoker.TagInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.ContentCardResp;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.AppletBizEnum;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.NUM_ONE;

/**
 * @Author zichengc.li
 * @Date 2025/1/7 14:26
 * @Description 意图主题 替换
 */
@Slf4j
@Service("IntentThemeReplacer")
public class IntentThemeReplacer extends AbstractReplacer {

    public static final String UN_KNOWN = "unknown";

    public static final String TAG_KEY_FORMAT = "%s&%s&%s";

    @QMapConfig(value = "position.properties", key = "title_priority_top", defaultValue = "true")
    public static boolean titlePriorityTop;

    @QMapConfig(value = "position.properties", key = "biz_city_theme_rank_tagcode", defaultValue = "business_other_qunaer_rank")
    public String bizCityThemeRankTagCode;

    @QMapConfig(value = "position.properties", key = "project_username_qunaer_identity_tagcode", defaultValue = "project_username_qunaer_identity")
    public String projectUsernameQunaerIdentityTagCode;

    @Resource
    private TagInvoker tagInvoker;

    @Resource
    private ThemeCardDqInvoker themeCardDqInvoker;

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        // 获取意图城市
        UserRequestContext userRequestContext = replaceRequest.getActionContext().getReqContext();
        String userName = userRequestContext.getUserName();
        String activityCode = replaceRequest.getActionContext().getStrategyConfig().getActivityCode();
        UserIntentionResponse.UserIntention userIntentionInfo = userIntentionDqInvoker.getUserIntention(userRequestContext, null);

        // 意图城市为空，再取定位城市
        String intentionCity = Objects.isNull(userIntentionInfo) || StringUtils.isEmpty(userIntentionInfo.getIntentionCity())
                ? Optional.ofNullable(JsonUtils.fromJson(userRequestContext.getBParam(), BParam.class)).map(BParam::getJumpCity).orElse(null)
                : userIntentionInfo.getIntentionCity();

        // 定位城市为空，不走替换操作
        if (StringUtils.isEmpty(intentionCity) || StringUtils.isEmpty(userName)) {
            log.info("intention_theme_strategy_user_intention_null, activityCode={}, un={}", activityCode, userName);
            QMonitor.recordOne("intention_theme_strategy_user_intention_null");
            return fieldResultMap;
        }

        // 取到门票就用门票，除此之外都用酒店兜底
        String intentionBiz = Optional.ofNullable(userIntentionInfo)
                .filter(item -> StringUtils.isNotBlank(item.getIntentionBiz()) && AppletBizEnum.TICKET.name().equals(item.getIntentionBiz()))
                .map(item -> AppletBizEnum.TICKET.name()).orElse(AppletBizEnum.HOTEL.name());

        // 调用标签系统，获取用户意向城市前一天里，热度最高的"游玩主题"
        String cityTheme = getCityTheme(userName, intentionBiz, intentionCity);
        if (StringUtils.isEmpty(cityTheme)) {
            log.info("intention_theme_strategy_tagger_theme_empty, activityCode={}, un={}, biz={}", activityCode, userName, intentionBiz);
            QMonitor.recordOne("intention_theme_strategy_tagger_theme_empty");
            return fieldResultMap;
        }

        // 获取分桶信息，如配置多个桶，桶不往下传递
        String bucket = Optional.ofNullable(replaceRequest.getActionContext().getResourceContext().getAbTestHits())
                .filter(item -> item.size() == NUM_ONE)
                .map(item -> new ArrayList<>(item.values()).get(0)).orElse(null);

        // 调用内容团队接口，获取此"游玩主题"的对应素材资源（imageUrl、subTitle、jumpUrl、imageColor）
        ContentCardResp.CardItem cardItem = themeCardDqInvoker.getThemeCardItem(cityTheme, intentionCity, intentionBiz, bucket, userRequestContext);
        if (Objects.isNull(cardItem) || StringUtils.isEmpty(cardItem.getImgUrl()) || StringUtils.isEmpty(cardItem.getRankingListName())
                || StringUtils.isEmpty(cardItem.getScheme()) || StringUtils.isEmpty(cardItem.getCardImgColor()) || StringUtils.isEmpty(cardItem.getImageColor())) {
            log.info("intention_theme_strategy_content_card_material_empty, activityCode={}, un={}, biz={}, theme={}", activityCode, userName, intentionCity, cityTheme);
            QMonitor.recordOne("intention_theme_strategy_content_card_material_empty");
            return fieldResultMap;
        }

        // 将imageUrl、subTitle、jumpUrl、imageColor塞进Map，往下游传递
        fieldResultMap.put(FieldConstant.JUMP_URL, cardItem.getScheme());
        fieldResultMap.put(FieldConstant.IMAGE_URL, StringUtils.defaultIfEmpty(cardItem.getCardImgUrl(), cardItem.getImgUrl()));
        fieldResultMap.put(FieldConstant.SUB_TITLE, cardItem.getRankingListName());
        fieldResultMap.put(FieldConstant.INTENTION_CITY, intentionCity);
        fieldResultMap.put(FieldConstant.IMAGE_COLOR, StringUtils.defaultIfEmpty(cardItem.getCardImgColor(), cardItem.getImageColor()));
        fieldResultMap.put(FieldConstant.COPY_WRITING, cardItem.getRankingListName());
        fieldResultMap.put(FieldConstant.CITY, intentionCity);
        // 新版腰卡需求，如果城市副标题替换成功，那么定位城市就不用展示
        if (titlePriorityTop && StringUtils.isNotBlank(cardItem.getRankingListName())) {
            fieldResultMap.put(FieldConstant.CITY, "null");
        }
        return fieldResultMap;
    }


    /**
     * 调用标签系统，获取用户意向城市前一天里，热度最高的"游玩主题"
     */
    public String getCityTheme(String userName, String biz, String city) {
        try {
            // 查询用户人群身份
            String identity = tagInvoker.queryTag(userName, projectUsernameQunaerIdentityTagCode);
            if (StringUtils.isEmpty(identity)) {
                log.info("intention_theme_strategy_tag_identity_empty, userName={}, biz={}, city={}", userName, biz, city);
                QMonitor.recordOne("intention_theme_strategy_tag_identity_empty");
            }
            // key拼接规则：人群身份&业务线&城市， 样例：学生群体1&ticket&乌鲁木齐 （业务线：hotel=趣住榜、ticket=趣玩榜
            String tagKey = String.format(TAG_KEY_FORMAT, StringUtils.defaultString(identity, UN_KNOWN), biz.toLowerCase(), city);
            // 查询用户所在城市热门主题
            return tagInvoker.queryTag(tagKey, bizCityThemeRankTagCode);
        } catch (Exception e) {
            log.error("intention_theme_strategy_tag_city_theme_error, userName={}, biz={}, city={}", userName, biz, city, e);
            QMonitor.recordOne("intention_theme_strategy_tag_city_theme_error");
            return null;
        }
    }


}
