package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.USER_NAME;


/**
 * 付费会员
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class PlusVipDqInvoker extends BaseDataQueryInvoker<PlusVipDqInvoker.PlusVipResponse, Map<String, String>> {

private static final String DEFAULT_CHANNEL="activity";
private static final String CHANNEL="channel";

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public PlusVipResponse parseResult(Map<String, String> params, String response) throws Exception {
        PlusVipResponse vipResponse = JsonUtils.fromJson(response, PlusVipResponse.class);
        if (vipResponse == null || vipResponse.getData() == null) {
            return null;
        }
        return vipResponse;
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("%s_%s", params.get(USER_NAME), params.get(CHANNEL));
    }

    public List<VipUserInfo> queryVipUserInfoList(String userName) {
        if (StringUtils.isBlank(userName)) {
            QMonitor.recordOne("queryVipUserInfoList_param_check_fail");
            return null;
        }
        Map<String, String> param = Maps.newHashMap();
        param.put(USER_NAME, userName);
        param.put(CHANNEL, DEFAULT_CHANNEL);
        return Optional.ofNullable(query(param)).map(PlusVipResponse::getData).orElse(null);
    }

    @Data
    public static class PlusVipResponse {
        private boolean ret;
        private int errCode;
        private String errMsg;
        private List<VipUserInfo> data;
    }

    @Data
    public static class VipUserInfo {
        private String userName;
        private String cardNo;
        private String cardCode;
        private String orderNo;
        private String channel;
        private VipUserChannelInfoModel vipUserChannelInfoModel;
        private int duration;
    }

    @Data
    public static class VipUserChannelInfoModel {
        private String channel;
        private String cardCode;
        private String channelName;
        private ChannelTypeEnum channelType;
    }


    public enum ChannelTypeEnum {
        GIFT(Collections.singletonList("gift"), "平台赠送"),
        FLIGHT(Collections.singletonList("flight"), "机票渠道仅可作废"),
        JOINT(Collections.singletonList("joint"), "联合会员"),
        EXTERNAL(Collections.singletonList("external"), "外部第三方分销"),
        INNER(Arrays.asList("inner", "inner_trans"), "内部渠道");

        private List<String> nameList;
        private String msg;

        ChannelTypeEnum(List<String> nameList, String msg) {
            this.nameList = nameList;
            this.msg = msg;
        }

        public List<String> getNameList() {
            return this.nameList;
        }

        public void setNameList(List<String> nameList) {
            this.nameList = nameList;
        }

        public String getMsg() {
            return this.msg;
        }

        public void setMsg(String msg) {
            this.msg = msg;
        }

    }
}
