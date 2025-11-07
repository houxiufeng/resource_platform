package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.config.ResourceReplaceContentConfig;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.BusinessTypeEnum;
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
 * @Author zichengc.li
 * @Date 2025/1/7 15:54
 * @Description 意图业务线顶部标题跳转链接 替换
 */
@Slf4j
@Service("IntentBizTopTitleJumpUrlReplacer")
public class IntentBizTopTitleJumpUrlReplacer extends AbstractReplacer {

    @Resource
    List<ReplaceFieldService> replaceFieldServiceList;

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        try {
            UserRequestContext reqContext = replaceRequest.getActionContext().getReqContext();
            UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(reqContext, null);
            if (userIntention == null || StringUtils.isBlank(userIntention.getIntentionBiz()) || StringUtils.isBlank(userIntention.getIntentionCity())) {
                return fieldResultMap;
            }
            // 替换主标题
            String topTitleUrl = "";
            String jumpUrl = "";
            Cparam cparam = StringUtils.isNotBlank(reqContext.getCParam()) ? JsonUtils.fromJson(reqContext.getCParam(), Cparam.class) : null;
            ReplaceFiledDto replaceFiledDto = ReplaceFiledDto.builder()
                    .cparam(cparam)
                    .userIntention(userIntention)
                    .userName(reqContext.getUserName())
                    .resourceCode(reqContext.getResourcePosCode()).build();

            for (ReplaceFieldService replaceFieldService : replaceFieldServiceList) {
                if (replaceFieldService.support(userIntention.getIntentionBiz()) && canReplace(replaceFiledDto)) {
                    // 国际酒店只替换跳转
                    if (BusinessTypeEnum.IHOTEL.name().equals(userIntention.getIntentionBiz())) {
                        jumpUrl = replaceFieldService.replaceJumpUrl(replaceFiledDto);
                        break;
                    }
                    // 其他biz先替换标题图，替换成功再替换跳转
                    topTitleUrl = replaceFieldService.replaceTopTitleUrlUrl(replaceFiledDto);
                    if (StringUtils.isBlank(topTitleUrl)) {
                        QMonitor.recordOne("yaoka_left_two_top_replace_title_url_blank");
                        return fieldResultMap;
                    }
                    jumpUrl = replaceFieldService.replaceJumpUrl(replaceFiledDto);
                    break;
                }
            }
            if (StringUtils.isBlank(jumpUrl) && StringUtils.isBlank(topTitleUrl)) {
                return fieldResultMap;
            }
            // 替换非空素材
            fieldResultMap.put(FieldConstant.TOP_TITLE_URL, topTitleUrl);
            fieldResultMap.put(FieldConstant.JUMP_URL, jumpUrl);
        } catch (Exception e) {
            log.error("yaoKaLeftTwoTopTitleBizReplaceStrategy_error request:", e);
            QMonitor.recordOne("yaoKaLeftTwoTopTitleBizReplaceStrategy_error");
        }
        return fieldResultMap;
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
