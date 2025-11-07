package com.qunar.marketing.resource.platform.position.controller;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.AuditStatusEnum;
import com.qunar.marketing.resource.platform.common.model.AuditCallbackParam;
import com.qunar.marketing.resource.platform.position.service.AuditService;
import org.springframework.web.bind.annotation.*;
import qunar.web.spring.annotation.JsonBody;

import javax.annotation.Resource;

/**
 * @author yunhe.wei
 */
@RestController
@RequestMapping("audit/")
public class AuditController {
    @Resource
    AuditService auditService;

    /**
     * 资源位审核成功回调
     *
     * @return {
     * "status": 0,//状态码
     * "message": "成功",//状态信息
     * "data": ""//数据
     * }
     * {
     * "data": {
     * "资源位名称": "测试",
     * "开始时间": "2023-12-12 12:12:12",
     * "变更原因": "测试",
     * "审批人": "yunhe.wei",
     * "活动名称": "测试",
     * "变更内容": "测试",
     * "内容详情": "测试",
     * "结束时间": "2023-12-12 12:12:12",
     * "资源位端": "APP"
     * },
     * "type": "consent",
     * "uuid": "8addccf28b2dae52018bcd9ba2a50998",
     * "applyUserId": "yunhe.wei",
     * "applyUserDept": "机票目的地事业群/技术中心/基础架构/市场研发",
     * "approvedUser": "yunhe.wei"
     * }
     */
    @PostMapping("resource/callback")
    @JsonBody
    public Boolean resourceAuditCallback(@RequestBody AuditCallbackParam auditCallbackParam) throws ServiceException {
        auditService.resourceAuditCallback(auditCallbackParam);
        return true;
    }

    @GetMapping("resource/flowOrderStatus")
    @JsonBody
    public AuditStatusEnum flowOrderStatus(String flowId) {
        return auditService.getFlowOrderStatus(flowId);
    }
}
