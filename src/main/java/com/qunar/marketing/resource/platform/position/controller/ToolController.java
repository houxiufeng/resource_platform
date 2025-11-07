package com.qunar.marketing.resource.platform.position.controller;


import com.google.common.collect.ImmutableMap;
import com.qunar.fd.qdoc.core.annotation.QInterfaceDoc;
import com.qunar.fd.qdoc.core.annotation.QResponse;
import com.qunar.fd.qdoc.core.annotation.QResponseDoc;
import com.qunar.fd.qdoc.core.annotation.QResponseDocs;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.RequestParamException;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.invoker.FlightLowPriceQueryInvoker;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.common.support.SystemCacheManager;
import com.qunar.marketing.resource.platform.position.PositionMapStruct;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.impl.GobrsFacadeImpl;
import com.qunar.marketing.resource.platform.position.engine.vo.PublicRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.PositionStatusEnum;
import com.qunar.marketing.resource.platform.position.schedule.ResourceAuditStatusChecker;
import com.qunar.marketing.resource.platform.position.service.ClientDeliveryManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import qunar.tc.schedule.MockParameter;
import qunar.web.spring.annotation.JsonBody;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 工具接口
 *
 * @author yunhe.wei
 */
@RestController
@RequestMapping("/tool/position")
public class ToolController {
    @Resource
    ResourceAuditStatusChecker resourceAuditStatusCheck;
    @Resource
    FlightLowPriceQueryInvoker flightLowPriceQueryInvoker;
    @Autowired
    private ClientDeliveryManager clientDeliveryManager;
    @Resource
    private MybatisManager mybatisManager;

    @Autowired
    private GobrsFacadeImpl gobrsFacade;


    @PostMapping("/loadRuleTest")
    @JsonBody
    private void loadRuleTest(String activityCode, Integer version) {
        gobrsFacade.loadRuleTest(activityCode, version);
    }


    @PostMapping("/resourceAuditStatusCheck")
    @JsonBody
    private void resourceAuditStatusCheck() throws Exception {
        resourceAuditStatusCheck.run(new MockParameter());
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/diff/doPublicDelivery")
    @QInterfaceDoc(define = "处理公共转发过来投放请求", type = "http", desc = "处理公共转发过来投放请求", scene = "经过公共进行转发的请求")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.engine.vo.yaoka.LowPriceAreaDisplayCard")})
    public Object doPublicDelivery(@RequestBody @Validated PublicRequestContext publicRequestContext) throws ServiceException {
        // 校验参数
        UserRequestContext userRequestContext = PositionMapStruct.INSTANT.convertUserRequestContext(publicRequestContext);
        Object renderResult = clientDeliveryManager.getProtocolConversionResult(userRequestContext);
        return renderResult;
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("flightLowPriceQueryInvoker")
    public Object flightLowPriceQueryInvoker(String userName, Cparam cparam, String arrCityName, String depCityName) {
        return flightLowPriceQueryInvoker.getFlightMoney(userName, cparam, arrCityName, depCityName);
    }

    @JsonBody
    @RequestMapping("/mock/qmonitor")
    public boolean mockQmq(@RequestParam String qm, @RequestParam String type, @RequestParam String key, @RequestParam String value) {
        if ("recordOne".equals(type)) {
            QMonitor.recordOne(qm);
        } else if ("recordQuantile".equals(type)) {
            QMonitor.recordQuantile(qm, 1);
        } else if ("ImmutableMap".equals(type)) {
            QMonitor.recordOne(qm, ImmutableMap.of(key, value));
        }
        return true;
    }

    @JsonBody
    @RequestMapping("/online/resource")
    public boolean onlineResource(@RequestParam(value = "id") Long id) {
        ResourcePositionDomain position = ResourcePositionDomain.builder()
                .id(id)
                .updateTime(new Date())
                .status(PositionStatusEnum.NORMAL.getCode()).build();
        return mybatisManager.updateByPrimaryKeySelective(position) > 0;
    }

    @Resource
    private SystemCacheManager systemCacheManager;

    @JsonBody(exConverter = RequestParamException.class)
    @GetMapping("testMq")
    public Object testMq(String key, String value) {
        systemCacheManager.sendToMq(key, value);
        return "ok";
    }
}
