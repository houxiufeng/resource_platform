package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.config.ResourceReplaceContentConfig;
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
 * @Date 2025/1/7 14:53
 * @Description 意图业务线跳转链接 替换
 */
@Slf4j
@Service("IntentBizJumpUrlReplacer")
public class IntentBizJumpUrlReplacer extends AbstractReplacer {

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;

    @Resource
    private List<ReplaceFieldService> replaceFieldServiceList;


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        try {
            // 查询用户意图接口
            UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(replaceRequest.getActionContext().getReqContext(), null);
            if (userIntention == null || StringUtils.isBlank(userIntention.getIntentionBiz()) || StringUtils.isBlank(userIntention.getIntentionCity())) {
                return fieldResultMap;
            }

            // 获取jumpUrl
            String jumpUrl = getJumpUrlByBiz(replaceRequest.getActionContext(), userIntention);
            if (StringUtils.isEmpty(jumpUrl)) {
                log.info("IntentBizJumpUrlReplacer_jumpUrl_empty, un={}, userIntention={}", replaceRequest.getActionContext().getReqContext().getUserName(), JsonUtils.toJson(userIntention));
                return fieldResultMap;
            }

            // 替换jumpUrl
            fieldResultMap.put(FieldConstant.JUMP_URL, jumpUrl);
        } catch (Exception e) {
            log.error("KingKongBizReplaceStrategy_error request:", e);
            QMonitor.recordOne("KingKongBizReplaceStrategy_error");
        }
        return fieldResultMap;
    }


    private String getJumpUrlByBiz(ActionContext actionContext, UserIntentionResponse.UserIntention userIntention) {
        ReplaceFiledDto replaceFiledDto = ReplaceFiledDto.builder()
                .userIntention(userIntention)
                .userName(actionContext.getReqContext().getUserName())
                .resourceCode(actionContext.getReqContext().getResourcePosCode()).build();
        for (ReplaceFieldService replaceFieldService : replaceFieldServiceList) {
            if (replaceFieldService.support(userIntention.getIntentionBiz()) && canReplace(replaceFiledDto)) {
                return replaceFieldService.replaceJumpUrl(replaceFiledDto);
            }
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
        boolean contains = intendedCities.contains(city);
        log.info("canReplace_result={}, userName={}, resourceCode={}", contains, replaceFiledDto.getUserName(), code);
        return contains;
    }


}
