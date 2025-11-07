package com.qunar.marketing.resource.platform.api.controller;

import com.qunar.fd.qdoc.core.annotation.*;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.RequestParamException;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.api.service.ResourcePositionApiService;
import com.qunar.marketing.resource.platform.common.support.LogIn;
import com.qunar.marketing.resource.platform.position.PositionMapStruct;
import com.qunar.marketing.resource.platform.position.engine.vo.AppletRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.ApplicationRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.ucenter.model.api.UserDetail;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

import qunar.web.spring.annotation.JsonBody;

import javax.annotation.Resource;

@RestController
@RequestMapping("/api/")
@QServiceDoc(define = "对外接口请求处理接口", desc = "对外接口请求处理接口", scene = "处理客户端请求", tags = "客户端、并发", baseUrl = "http://ip:port/api", prodHost = "resourceplatform.corp.qunar.com")
public class ClientController<T extends ContentCommonConfigVo> {

    @Resource
    private ResourcePositionApiService resourcePositionApiService;


    /**
     * 对接小程序(有协议转换的接口)
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/doAppletDelivery")
    @QInterfaceDoc(define = "处理小程序前端的请求", type = "http", desc = "处理小程序前端的请求", scene = "处理小程序前端的请求")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.engine.vo.yaoka.LowPriceAreaDisplayCard")})
    public Object doAppletDelivery(@RequestBody @Validated AppletRequestContext appletRequestContext, @LogIn(required = false) UserDetail userDetail) throws ServiceException {
        return null;
    }


    /**
     * 对接小程序
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/resource/applet")
    @QInterfaceDoc(define = "处理小程序前端的请求", type = "http", desc = "处理小程序前端的请求", scene = "处理小程序前端的请求")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.engine.vo.yaoka.LowPriceAreaDisplayCard")})
    public ResourceGroupResult<T> resourceApplet(@RequestBody @Validated AppletRequestContext appletRequestContext, @LogIn(required = false) UserDetail userDetail) throws ServiceException {
        UserRequestContext userRequestContext = PositionMapStruct.INSTANT.convertUserRequestContext(appletRequestContext);
        userRequestContext.setUserNameAndUserId(userDetail);

        ResourceGroupResult<T> resourceGroupResult = (ResourceGroupResult<T>) resourcePositionApiService.getResourceResult(userRequestContext);
        if (resourceGroupResult == null) {
            QMonitor.recordOne("resource_applet_null_result_" + appletRequestContext.getResourcePosCode());
        }
        return resourceGroupResult;
    }


    /**
     * 对接APP(有协议转换的)
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/doAppDelivery")
    @QInterfaceDoc(define = "处理APP的直接请求", type = "http", desc = "处理APP的直接请求", scene = "处理APP的直接请求")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.engine.vo.yaoka.LowPriceAreaDisplayCard")})
    public Object doAppDelivery(@RequestBody @Validated ApplicationRequestContext applicationRequestContext, @LogIn(required = false) UserDetail userDetail) throws ServiceException {
        UserRequestContext userRequestContext = PositionMapStruct.INSTANT.convertUserRequestContext(applicationRequestContext);
        userRequestContext.setUserNameAndUserId(userDetail);
        if (Objects.nonNull(userDetail)) {
            applicationRequestContext.setUserId(String.valueOf(userDetail.getUid()));
            applicationRequestContext.setUserName(userDetail.getUsername());
        }
        Object protocolConversionResult = resourcePositionApiService.getResourceResult(userRequestContext);
        if (protocolConversionResult == null) {
            QMonitor.recordOne("doAppDelivery_null_result_" + applicationRequestContext.getResourcePosCode());
        }
        return protocolConversionResult;
    }


    /**
     * 对接APP
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/resource/app")
    @QInterfaceDoc(define = "处理APP的直接请求", type = "http", desc = "处理APP的直接请求", scene = "处理APP的直接请求")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.engine.vo.yaoka.LowPriceAreaDisplayCard")})
    public ResourceGroupResult<T> resourceApp(@RequestBody @Validated ApplicationRequestContext applicationRequestContext, @LogIn(required = false) UserDetail userDetail) throws ServiceException {
        UserRequestContext userRequestContext = PositionMapStruct.INSTANT.convertUserRequestContext(applicationRequestContext);
        userRequestContext.setUserNameAndUserId(userDetail);
        if (Objects.nonNull(userDetail)) {
            applicationRequestContext.setUserId(String.valueOf(userDetail.getUid()));
            applicationRequestContext.setUserName(userDetail.getUsername());
        }
        ResourceGroupResult<T> resourceGroupResult = (ResourceGroupResult<T>) resourcePositionApiService.getResourceResult(userRequestContext);
        if (resourceGroupResult == null) {
            QMonitor.recordOne("resource_app_null_result_" + applicationRequestContext.getResourcePosCode());
        }
        return resourceGroupResult;
    }


}
