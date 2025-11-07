package com.qunar.marketing.resource.platform.api.controller;

import com.qunar.fd.qdoc.core.annotation.QInterfaceDoc;
import com.qunar.fd.qdoc.core.annotation.QResponse;
import com.qunar.fd.qdoc.core.annotation.QResponseDoc;
import com.qunar.fd.qdoc.core.annotation.QResponseDocs;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.RequestParamException;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.SentinelUtil;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.support.LogIn;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.position.PositionMapStruct;
import com.qunar.marketing.resource.platform.position.engine.vo.AppletRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.ApplicationRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.service.ClientDeliveryManager;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import com.qunar.ucenter.model.api.UserDetail;
import org.apache.commons.lang3.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import qunar.web.spring.annotation.JsonBody;

import javax.annotation.Resource;

@RestController
@RequestMapping(("/api/resource/tool"))
public class ResourceToolController<T extends ContentCommonConfigVo> {

    @Resource
    private ClientDeliveryManager clientDeliveryManager;

    @Resource
    private RedisManager redisManager;


    /**
     * 对接小程序
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/old/applet")
    @QInterfaceDoc(define = "处理小程序前端的请求", type = "http", desc = "处理小程序前端的请求", scene = "处理小程序前端的请求")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.engine.vo.yaoka.LowPriceAreaDisplayCard")})
    public ResourceGroupResult<T> resourceAppletOld(@RequestBody @Validated AppletRequestContext appletRequestContext, @LogIn(required = false) UserDetail userDetail) throws ServiceException {
            if (StringUtils.isBlank(appletRequestContext.getLat()) || StringUtils.isBlank(appletRequestContext.getLgt())) {
                QMonitor.recordOne("missing_latitude_or_longitude");
            }
            preCheck(appletRequestContext.getResourcePosCode());
            SentinelUtil.checkQps("/resource/applet/" + appletRequestContext.getResourcePosCode());
            UserRequestContext userRequestContext = PositionMapStruct.INSTANT.convertUserRequestContext(appletRequestContext);
            userRequestContext.setUserNameAndUserId(userDetail);
           return clientDeliveryManager.getResourceGroupResult(userRequestContext);
    }


    /**
     * 对接APP(有协议转换的)
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/old/doAppDelivery")
    @QInterfaceDoc(define = "处理APP的直接请求", type = "http", desc = "处理APP的直接请求", scene = "处理APP的直接请求")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.engine.vo.yaoka.LowPriceAreaDisplayCard")})
    public Object doAppDeliveryOld(@RequestBody @Validated ApplicationRequestContext applicationRequestContext, @LogIn(required = false) UserDetail userDetail) throws ServiceException {
            preCheck(applicationRequestContext.getResourcePosCode());
            SentinelUtil.checkQps("/doAppDelivery/" + applicationRequestContext.getResourcePosCode());
            UserRequestContext userRequestContext = PositionMapStruct.INSTANT.convertUserRequestContext(applicationRequestContext);
            userRequestContext.setUserNameAndUserId(userDetail);
           return clientDeliveryManager.getProtocolConversionResult(userRequestContext);
    }


    /**
     * 对接APP
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/old/app")
    @QInterfaceDoc(define = "处理APP的直接请求", type = "http", desc = "处理APP的直接请求", scene = "处理APP的直接请求")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.engine.vo.yaoka.LowPriceAreaDisplayCard")})
    public ResourceGroupResult<T> resourceAppOld(@RequestBody @Validated ApplicationRequestContext applicationRequestContext, @LogIn(required = false) UserDetail userDetail) throws ServiceException {
            preCheck(applicationRequestContext.getResourcePosCode());
            SentinelUtil.checkQps("/resource/app/" + applicationRequestContext.getResourcePosCode());
            UserRequestContext userRequestContext = PositionMapStruct.INSTANT.convertUserRequestContext(applicationRequestContext);
            userRequestContext.setUserNameAndUserId(userDetail);
            return clientDeliveryManager.getResourceGroupResult(userRequestContext);
    }


    private void preCheck(String posCode) throws ServiceException {
        if (!redisManager.exists(ResourcePositionService.getPosCacheKey(posCode))) {
            throw new ServiceException(ErrorEnum.RESOURCE_NOT_EXIST.getCode(), ErrorEnum.RESOURCE_NOT_EXIST.getMessage() + ":" + posCode);
        }
    }

}
