package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.EmployeeInfoResp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

/**
 * 员工信息接口
 */
@Slf4j
@Component
public class EmployeeInfoInvoker {

    @QMapConfig(value = "invoker.properties", key = "employee_info_url", defaultValue = "http://newisapi.corp.qunar.com/isapi/employees/queryOne")
    private static String emplInfoUrl;

    @QMapConfig(value = "invoker.properties", key = "employee_info_timeout", defaultValue = "1000")
    private static long emplInfoTimeout;

    public EmployeeInfoResp.EmplInfo getEmployeeInfo(String rtxAccount) {
        try {
            String url = AsyncHttpUtil.getUrlAppendParams(emplInfoUrl, ImmutableMap.of("rtxAccount", rtxAccount));
            String resp = AsyncHttpUtil.syncGet(url, null, "employee_info", emplInfoTimeout);
            EmployeeInfoResp employeeInfoResp = JsonUtils.fromJson(resp, EmployeeInfoResp.class);
            if (employeeInfoResp == null || employeeInfoResp.getStatus() != 0) {
                log.error("get_employee_info_resp_null, rtxAccount:{}", rtxAccount);
                QMonitor.recordOne("get_employee_info_resp_null");
                return null;
            }
            return employeeInfoResp.getData();
        } catch (Exception e) {
            log.error("get_employee_info_error, rtxAccount:{}", rtxAccount, e);
            QMonitor.recordOne("get_employee_info_error");
        }
        return null;
    }
}
