package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * @Author zichengc.li
 * @Date 2025/3/4 19:43
 * @Description 社媒跳转链接-替换策略
 */
@Slf4j
@Service("SocialMediaJumpUrlReplacer")
public class SocialMediaJumpUrlReplacer extends AbstractReplacer {


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        String appBannerJumpUrl = replaceRequest.getActionContext().getResourceContext().getInterfaceCallResult();
        fieldResultMap.put(FieldConstant.APP_BANNER_JUMP_URL, appBannerJumpUrl);
        return fieldResultMap;
    }


}

