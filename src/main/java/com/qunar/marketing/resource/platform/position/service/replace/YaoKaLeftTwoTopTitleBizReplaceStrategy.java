package com.qunar.marketing.resource.platform.position.service.replace;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.config.ResourceReplaceContentConfig;
import com.qunar.marketing.resource.platform.position.enums.BusinessTypeEnum;
import com.qunar.marketing.resource.platform.position.enums.ReplaceContentEnum;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceContentRequest;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceFiledDto;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import com.qunar.marketing.resource.platform.position.service.replace.biz.ReplaceFieldService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;


/**
 * @author yunhe.wei
 * APP四大金刚顶部标题不同业务线替换策略
 * 上传到oss文件名 规则：时间-昵称-模板id-主标题-背景图id-副标题，文件名为md5（时间-昵称-模板id-主标题-背景图id-副标题）
 */
@Slf4j
@Service
public class YaoKaLeftTwoTopTitleBizReplaceStrategy extends ReplaceStrategy {

    @Resource
    List<ReplaceFieldService> replaceFieldServiceList;
    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;

    /**
     * 如果策略需要构造多个彼此有关联的字段时，重写此方法
     */
    @Override
    public void buildRelationshipField(ReplaceContentRequest request) {
        try {
            UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(request.getUserRequestContext(), null);
            log.info("用戶:{},APP四大金刚顶部标题不同业务线替换策略意图结果:{}", request.getUserRequestContext().getUserName(), userIntention != null ? JsonUtils.toJson(userIntention):"null");
            if (userIntention == null || StringUtils.isBlank(userIntention.getIntentionBiz()) || StringUtils.isBlank(userIntention.getIntentionCity())) {
                return;
            }
            // 替换主标题
            String topTitleUrl = "";
            String jumpUrl = "";
            Cparam cparam = null;
            if (StringUtils.isNotBlank(request.getUserRequestContext().getCParam())) {
                cparam = JsonUtils.fromJson(request.getUserRequestContext().getCParam(), Cparam.class);
            }
            ReplaceFiledDto replaceFiledDto = ReplaceFiledDto.builder().cparam(cparam).resourceCode(request.getUserRequestContext().getResourcePosCode()).userIntention(userIntention).userName(request.getUserRequestContext().getUserName()).build();
            for (ReplaceFieldService replaceFieldService : replaceFieldServiceList) {
                String intentionBiz = userIntention.getIntentionBiz();
                if (replaceFieldService.support(intentionBiz) && canReplace(replaceFiledDto)) {
                    // 国际酒店只替换跳转
                    if (intentionBiz.equals(BusinessTypeEnum.IHOTEL.name())) {
                        jumpUrl = replaceFieldService.replaceJumpUrl(replaceFiledDto);
                        break;
                    }
                    // 其他biz先替换标题图，替换成功再替换跳转
                    topTitleUrl = replaceFieldService.replaceTopTitleUrlUrl(replaceFiledDto);
                    if (StringUtils.isBlank(topTitleUrl)) {
                        QMonitor.recordOne("yaoka_left_two_top_replace_title_url_blank");
                        return;
                    }
                    jumpUrl = replaceFieldService.replaceJumpUrl(replaceFiledDto);
                    break;
                }
            }
            if (StringUtils.isBlank(jumpUrl) && StringUtils.isBlank(topTitleUrl)) {
                return;
            }
            // 替换非空素材
            Map<ReplaceContentEnum, String> newReplaceContentMap = Maps.newHashMap();
            if (StringUtils.isNotBlank(topTitleUrl)) {
                newReplaceContentMap.put(ReplaceContentEnum.TOP_TITLE_URL, topTitleUrl);
            }
            if (StringUtils.isNotBlank(jumpUrl)) {
                newReplaceContentMap.put(ReplaceContentEnum.JUMP_URL, jumpUrl);
            }
            request.setReplaceContentMap(newReplaceContentMap);
        } catch (Exception e) {
            log.error("yaoKaLeftTwoTopTitleBizReplaceStrategy_error request:{}", JsonUtils.toJson(request), e);
            QMonitor.recordOne("yaoKaLeftTwoTopTitleBizReplaceStrategy_error");
        }
    }

    @Override
    public String getJumpUrl(ReplaceContentRequest request) {
        Map<ReplaceContentEnum, String> replaceContentMap = request.getReplaceContentMap();
        if (replaceContentMap != null) {
            return replaceContentMap.get(ReplaceContentEnum.JUMP_URL);
        }
        return null;
    }

    @Override
    public String getTopTitleUrl(ReplaceContentRequest request) {
        Map<ReplaceContentEnum, String> replaceContentMap = request.getReplaceContentMap();
        if (replaceContentMap != null) {
            return replaceContentMap.get(ReplaceContentEnum.TOP_TITLE_URL);
        }
        return null;
    }

    public boolean canReplace(ReplaceFiledDto replaceFiledDto) {
        // 获取素材配置
        String code = replaceFiledDto.getResourceCode();
        String biz = replaceFiledDto.getUserIntention().getIntentionBiz();
        ResourceReplaceContentConfig.ResourceReplace resourceReplace = ResourceReplaceContentConfig.getResourceReplace(code, biz);
        if (resourceReplace == null) {
            return false;
        }
        // 获取要替换城市
        List<String> intendedCities = resourceReplace.getIntendedCities();
        if (CollectionUtils.isEmpty(intendedCities)) {
            QMonitor.recordOne("intend_cities_is_empty");
            return false;
        }
        // 匹配城市和业务线
        String city = replaceFiledDto.getUserIntention().getIntentionCity();
        return intendedCities.contains(city);
    }
}
