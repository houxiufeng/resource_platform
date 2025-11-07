package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.resp.SocialMediaResp;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.HttpStatus;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import java.util.Map;

import static com.qunar.marketing.resource.platform.api.invoker.IdentityDqInvoker.USER_NAME;

/**
 * 公共社媒身份接口
 * @author xiaokai.lin
 * @date 2024/12/23 19:14
 * @desc <a href="https://wiki.corp.qunar.com/pages/viewpage.action?pageId=1026638733">...</a>
 */
@Slf4j
@Service
@DependsOn("invokerConfig")
public class SocialMediaDqInvoker extends BaseDataQueryInvoker<SocialMediaResp.IdentityData, Map<String, String>> {

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return JsonUtils.toJson(ImmutableMap.of(USER_NAME, params.get(USER_NAME)));
    }

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public SocialMediaResp.IdentityData parseResult(Map<String, String> params, String response) throws Exception {
        SocialMediaResp socialMediaResp = JsonUtils.fromJson(response, SocialMediaResp.class);
        if (socialMediaResp == null || socialMediaResp.getCode() != HttpStatus.SC_OK) {
            log.info("social_media_resp_parse_error, un:{}", params.get(USER_NAME));
            QMonitor.recordOne("social_media_resp_parse_error");
            return null;
        }
        return socialMediaResp.getData();
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("smi_%s", params.get(USER_NAME));
    }

    public SocialMediaResp.IdentityData getSocialMedia(String userName) {
        return StringUtils.isNotBlank(userName) ? query(ImmutableMap.of(USER_NAME, userName)) : null;
    }
}
