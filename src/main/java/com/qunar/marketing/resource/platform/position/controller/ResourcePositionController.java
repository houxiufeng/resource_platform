package com.qunar.marketing.resource.platform.position.controller;


import com.qunar.fd.qdoc.core.annotation.*;
import com.qunar.market.exception.RequestParamException;
import com.qunar.marketing.resource.platform.common.invoker.QtUserInvoker;
import com.qunar.marketing.resource.platform.common.model.MoFangUser;
import com.qunar.marketing.resource.platform.position.model.dto.*;
import com.qunar.marketing.resource.platform.position.model.vo.OptionVo;
import com.qunar.marketing.resource.platform.position.model.vo.ProvinceCityMappingVO;
import com.qunar.marketing.resource.platform.position.model.vo.ResourcePageVo;
import com.qunar.marketing.resource.platform.position.model.vo.SearchOptionVo;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import qunar.web.spring.annotation.JsonBody;

import javax.annotation.Resource;
import java.util.List;

/**
 * 资源位管理接口
 *
 * @author yunhe.wei
 */
@RestController
@RequestMapping("/resource/manage")
@QServiceDoc(define = "资源位管理接口", desc = "资源位管理接口", scene = "资源位管理接口", tags = "资源位管理接口", baseUrl = "useroperation.corp.qunar.com", prodHost = "useroperation.corp.qunar.com")
public class ResourcePositionController {

    @Resource
    private QtUserInvoker qtUserInvoker;

    @Resource
    private ResourcePositionService resourcePositionService;

    /**
     * 根据Qt用户名模糊搜索用户列表
     *
     * @param qtUserName Qt用户名
     * @return 用户列表
     */
    @JsonBody
    @GetMapping("/qtUserInfos")
    @QInterfaceDoc(define = "根据Qt用户名模糊搜索用户列表", type = "http", desc = "根据Qt用户名模糊搜索用户列表", scene = "根据Qt用户名模糊搜索用户列表")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "List<String>")
    })
    public List<String> resourceAuditCallback(@QTypeDoc(name = "qtUserName", desc = "Qt用户名") String qtUserName) {
        return qtUserInvoker.qtUserInfo(qtUserName);
    }

    /**
     * 添加资源位
     *
     * @param resourceInsertDto 资源位配置
     * @param moFangUser        魔方用户信息
     * @return true：添加成功
     */
    @PostMapping("/insert")
    @JsonBody(exConverter = RequestParamException.class)
    @QInterfaceDoc(define = "添加资源位", type = "http", desc = "添加资源位", scene = "添加资源位")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "Boolean")
    })
    public boolean insert(@RequestBody @Validated ResourceInsertDto resourceInsertDto, MoFangUser moFangUser) throws Exception {
        int insert = resourcePositionService.insert(resourceInsertDto, moFangUser);
        return insert > 0;
    }

    /**
     * 根据资源位id查询资源位详情
     *
     * @param id 资源位id
     * @return 资源位详情数据
     */
    @JsonBody
    @GetMapping("/query")
    @QInterfaceDoc(define = "查询资源位", type = "http", desc = "查询资源位", scene = "查询资源位")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.model.vo.ResourceDetailVo")
    })
    public ResourceDetailResponse queryByPrimaryKey(@QTypeDoc(name = "id", desc = "资源位id") Long id, @QTypeDoc(name = "resourceCode", desc = "资源位code") String resourceCode) {
        return resourcePositionService.queryResourceDetail(id, resourceCode);
    }

    /**
     * 更新资源位
     *
     * @param resourceUpdateDto 资源位配置
     * @param moFangUser        魔方用户信息
     * @return true：更新成功
     */
    @PostMapping("/update")
    @JsonBody(exConverter = RequestParamException.class)
    @QInterfaceDoc(define = "更新资源位", type = "http", desc = "更新资源位", scene = "更新资源位")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "Boolean")
    })
    public boolean update(@RequestBody @Validated ResourceUpdateDto resourceUpdateDto, MoFangUser moFangUser) throws Exception {
        int update = resourcePositionService.update(resourceUpdateDto, moFangUser);
        return update > 0;
    }

    /**
     * 查询资源位列表
     *
     * @param resourcePageDto 分页参数
     * @return 资源位列表
     */
    @JsonBody
    @GetMapping("/list")
    @QInterfaceDoc(define = "查询资源位列表", type = "http", desc = "查询资源位列表", scene = "查询资源位列表")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.model.vo.ResourcePageVo")
    })
    public ResourcePageVo list(ResourcePageDto resourcePageDto, MoFangUser moFangUser) {
        return resourcePositionService.queryList(resourcePageDto, moFangUser);
    }

    /**
     * 获取资源位code列表
     *
     * @param containGroup true：含资源位组
     * @param code         需要排除的资源位code
     * @return 资源位code列表
     */
    @JsonBody
    @GetMapping("/query/code")
    @QInterfaceDoc(define = "获取资源位code", type = "http", desc = "获取资源位code", scene = "获取资源位code")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "List<Long>")
    })
    public List<ResourceCodeDto> queryCodeList(@RequestParam(defaultValue = "false") boolean containGroup,
                                               @QTypeDoc(name = "code", desc = "资源位code") String code) {
        return resourcePositionService.queryCodeList(containGroup, code);
    }

    /**
     * 获取可选项
     *
     * @return 可选项列表
     */
    @JsonBody
    @GetMapping("/get/options")
    @QInterfaceDoc(define = "获取可选项", type = "http", desc = "获取可选项", scene = "获取可选项")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "List<String>")
    })
    public OptionVo getOptions(@RequestParam(required = false) String resourceCode) {
        return resourcePositionService.getOptions(resourceCode);
    }

    @GetMapping("/delete")
    @JsonBody(exConverter = RequestParamException.class)
    @QInterfaceDoc(define = "删除资源位", type = "http", desc = "删除资源位", scene = "删除资源位")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "true：开启删除流程", bindValueType = "Boolean")
    })
    public boolean delete(@RequestParam(value = "id") Long id, MoFangUser moFangUser) throws Exception {
        return resourcePositionService.delete(moFangUser, id);
    }

    @PostMapping("/revoke/audit")
    @JsonBody(exConverter = RequestParamException.class)
    @QInterfaceDoc(define = "撤销审核", type = "http", desc = "撤销审核", scene = "撤销审核")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "true：撤销成功", bindValueType = "Boolean")
    })
    public boolean revokeAudit(@RequestBody RevokeAuditDto revokeAuditDto, MoFangUser moFangUser) throws Exception {
        return resourcePositionService.revokeAudit(revokeAuditDto, moFangUser);
    }


    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/provinceList")
    public ProvinceCityMappingVO provinceCityMapping() {
        return resourcePositionService.provinceCityMapping();
    }

    @JsonBody
    @RequestMapping("/search/options")
    public SearchOptionVo searchOptions() {
        return resourcePositionService.searchOptions();
    }
}
