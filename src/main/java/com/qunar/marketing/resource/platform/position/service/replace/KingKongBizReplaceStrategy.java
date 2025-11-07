package com.qunar.marketing.resource.platform.position.service.replace;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.position.config.ResourceReplaceContentConfig;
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


@Slf4j
@Service
public class KingKongBizReplaceStrategy extends ReplaceStrategy {


    @Resource
    List<ReplaceFieldService> replaceFieldServiceList;
    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;

    /**
     *
     */
    @Override
    public void buildRelationshipField(ReplaceContentRequest request) {
        try {
            UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(request.getUserRequestContext(), null);
            log.info("用戶:{},kingkong不同业务线替换策略意图结果:{}", request.getUserRequestContext().getUserName(), userIntention != null ? JsonUtils.toJson(userIntention):"null");
            if (userIntention == null || StringUtils.isBlank(userIntention.getIntentionBiz()) || StringUtils.isBlank(userIntention.getIntentionCity())) {
                return;
            }
            Map<ReplaceContentEnum, String> newReplaceContentMap = Maps.newHashMap();

            // 替换jumpUrl
            String jumpUrl = getJumpUrlByBiz(request, userIntention);
            if (StringUtils.isNotBlank(jumpUrl)) {
                newReplaceContentMap.put(ReplaceContentEnum.JUMP_URL, jumpUrl);
            }
            request.setReplaceContentMap(newReplaceContentMap);
        } catch (Exception e) {
            log.error("KingKongBizReplaceStrategy_error request:{}", JsonUtils.toJson(request), e);
            QMonitor.recordOne("KingKongBizReplaceStrategy_error");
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

    private String getJumpUrlByBiz(ReplaceContentRequest request, UserIntentionResponse.UserIntention userIntention) {
        String jumpUrl = "";
        ReplaceFiledDto replaceFiledDto = ReplaceFiledDto.builder().resourceCode(request.getUserRequestContext().getResourcePosCode()).userIntention(userIntention).userName(request.getUserRequestContext().getUserName()).build();
        for (ReplaceFieldService replaceFieldService : replaceFieldServiceList) {
            String intentionBiz = userIntention.getIntentionBiz();
            if (replaceFieldService.support(intentionBiz) && canReplace(replaceFiledDto)) {
                jumpUrl = replaceFieldService.replaceJumpUrl(replaceFiledDto);
                break;
            }
        }
        return jumpUrl;
    }


}
