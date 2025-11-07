package com.qunar.marketing.resource.platform.api.service.validator;


import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.validate.AbstractQTableValidator;
import qunar.tc.qconfig.client.validate.ValidateQCell;
import qunar.tc.qconfig.client.validate.ValidateQRow;
import qunar.tc.qconfig.client.validate.ValidateQTable;

import java.util.Collection;


/**
 * service_router.t 配置文件校验
 *
 * @author huihui.yan
 * @Date 2024年9月29日11:37:55
 */
@Slf4j
@Service
public class ServiceRouterValidateService extends AbstractQTableValidator {

    @Override
    protected void doValidate(ValidateQTable table) {
        Collection<ValidateQRow> rows = table.rows();
        for (ValidateQRow row : rows) {
            ValidateQCell resourcePosCode = row.get("resourcePosCode");
            if (StringUtils.isBlank(resourcePosCode.value())) {
                row.error("资源位code码不能为空");
                break;
            }

            ValidateQCell serviceName = row.get("serviceName");
            if (StringUtils.isBlank(serviceName.value())) {
                row.error("资源位对应的服务 serviceName 不能为空");
                break;
            }
        }
    }
}
