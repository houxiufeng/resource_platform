package com.qunar.marketing.resource.platform.position.model;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.position.enums.ServiceTypeEnum;
import lombok.Data;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import qunar.tc.qconfig.client.impl.QConfigTranslator;
import qunar.tc.qconfig.client.spring.QConfigField;

@Data
public class RemoteServiceInfo {
    private String resPosCode;
    private String activityCode;
    private String serviceName;
    private ServiceTypeEnum type;
    private String method;
    private String url;
    @QConfigField(value = JSONTranslator.class)
    private JSONObject params;
    private Integer timeout;
    private String monitor;
    private String ingestor;
    private String rule;

    @Slf4j
    public static class JSONTranslator extends QConfigTranslator<JSONObject> {
        @SneakyThrows
        @Override
        public JSONObject translate(String s) {
            try {
                if (StringUtils.isBlank(s)) {
                    return new JSONObject();
                }
                return JsonUtils.fromJson(s, JSONObject.class);
            } catch (Exception e) {
                log.error("remote_service_config.t json字段解析错误，解析内容:{}", s, e);
                QMonitor.recordOne("remote_service_config_fields_parse_error");
                throw new ServiceException(ErrorEnum.REMOTE_SERVICE_JSON_FIELD_CONFIG_ERROR.getCode(), ErrorEnum.REMOTE_SERVICE_JSON_FIELD_CONFIG_ERROR.getMessage());
            }

        }
    }
}
