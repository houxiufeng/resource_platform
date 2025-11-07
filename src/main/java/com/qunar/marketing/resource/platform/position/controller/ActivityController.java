package com.qunar.marketing.resource.platform.position.controller;


import com.qunar.fd.qdoc.core.annotation.*;
import com.qunar.market.exception.RequestParamException;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.model.MoFangUser;
import com.qunar.marketing.resource.platform.position.config.IdentityStrategyConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.ActivityHistoryCacheInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.ReplaceOptionLoadRequest;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.model.FrontModuleVo;
import com.qunar.marketing.resource.platform.position.model.WhiteUserParam;
import com.qunar.marketing.resource.platform.position.model.dto.*;
import com.qunar.marketing.resource.platform.position.model.vo.ActivityDetailVoPageVo;
import com.qunar.marketing.resource.platform.position.schedule.ActivityHistoryConsistencyChecker;
import com.qunar.marketing.resource.platform.position.schedule.ResourcePositionConsistencyChecker;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import com.qunar.marketing.resource.platform.position.service.WhiteUserService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.tc.qmq.Message;
import qunar.tc.qmq.MessageProducer;
import qunar.web.spring.annotation.JsonBody;

import javax.annotation.Resource;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 资源位管理接口
 *
 * @author yunhe.wei
 */
@RestController
@RequestMapping("/activity/manage")
@QServiceDoc(define = "活动管理相关接口", desc = "活动管理相关接口", scene = "活动管理", tags = "活动管理", baseUrl = "http://ip:port/activity/manage", prodHost = "useroperation.corp.qunar.com")
public class ActivityController {

    @Autowired
    private ActivityService activityService;

    @Resource
    private WhiteUserService whiteUserService;

    @Value("${position.resource.activity.change.subject}")
    private String subject;

    @Value("${flight.user.operation.activity.change.subject}")
    private String subjectflight;

    @Autowired
    private ResourcePositionService resourcePositionService;

    @Autowired
    private ActivityHistoryConsistencyChecker activityHistoryConsistencyChecker;

    @Autowired
    private ResourcePositionConsistencyChecker resourcePositionConsistencyChecker;
    @QMapConfig(value = "system-config.properties", key = "default_max_file_size", defaultValue = "5242880")
// 5 * 1024 * 1024 设置最大文件大小为5MB
    private static long defaultMaxFileSize;


    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/updateStatus")
    @QInterfaceDoc(define = "更新活动状态", type = "http", desc = "更新活动状态", scene = "更新活动状态")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean updateStatus(@Validated @RequestBody UpdateStatusDto updateStatusDto, MoFangUser moFangUser) throws ServiceException {
        return activityService.updateStatusLock(updateStatusDto, moFangUser);
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/refreshPosCache/{posCode}")
    @QInterfaceDoc(define = "刷新资源位缓存", type = "http", desc = "刷新资源位缓存", scene = "刷新资源位缓存")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean refreshPosCache(@PathVariable("posCode") String posCode) throws ServiceException {
        return resourcePositionService.cacheConsistencyCheck(posCode);
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/refreshActivityCache/{posCode}")
    @QInterfaceDoc(define = "刷新某个活动缓存", type = "http", desc = "刷新某个活动缓存", scene = "刷新某个活动缓存")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean refreshActivityCache(@PathVariable("posCode") String posCode) throws ServiceException {
        return activityService.cacheConsistencyCheck(posCode);
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/getCacheInfo/{activityCode}/{version}")
    @QInterfaceDoc(define = "刷新某个活动缓存", type = "http", desc = "刷新某个活动缓存", scene = "刷新某个活动缓存")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public ActivityHistoryCacheInfo refreshActivityCache(@PathVariable("activityCode") String activityCode, @PathVariable("version") Integer version) throws ServiceException {
        return activityService.getActivityCache(activityCode, version, false);
    }


    @JsonBody(exConverter = RequestParamException.class)
    @GetMapping("/syncAll")
    public String syncAll() throws Exception {
        activityHistoryConsistencyChecker.run(null);
        resourcePositionConsistencyChecker.run(null);
        return "success";
    }


    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/startGray")
    @QInterfaceDoc(define = "开始灰度", type = "http", desc = "开始灰度接口", scene = "开始灰度接口")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean startGray(@Validated @RequestBody ActivityStatusChangeDto activityStatusChangeDto, MoFangUser moFangUser) throws ServiceException {
        UpdateStatusDto updateStatusDto = new UpdateStatusDto();
        updateStatusDto.setCode(activityStatusChangeDto.getCode());
        updateStatusDto.setVersion(activityStatusChangeDto.getVersion());
        updateStatusDto.setTargetActivityStatusEnum(ActivityStatusEnum.GRAY);
        return activityService.updateStatusLock(updateStatusDto, moFangUser);
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/online")
    @QInterfaceDoc(define = "灰度活动设置上线", type = "http", desc = "活动上线接口", scene = "活动上线接口")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean activityOnline(@RequestBody ActivityStatusChangeDto activityStatusChangeDto, MoFangUser moFangUser) throws ServiceException {
        //更新数据库
        activityService.activityOnlineWrapper(activityStatusChangeDto, moFangUser);
        //更新缓存
        activityService.updateActivityAllCache(activityStatusChangeDto.getCode(), activityStatusChangeDto.getVersion());
        return true;

    }

    @Autowired
    private MessageProducer messageProducer;


    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/sendMsg")
    @QInterfaceDoc(define = "活动下线", type = "http", desc = "活动下线", scene = "活动下线")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean sendMsg(@RequestBody String body) throws ServiceException {
        Message message = messageProducer.generateMessage(subject);
        message.setProperty("order", "1");
        messageProducer.sendMessage(message);
        return true;
    }


    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/offline")
    @QInterfaceDoc(define = "活动下线", type = "http", desc = "活动下线", scene = "活动下线")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})

    public Boolean activityOffline(@RequestBody ActivityStatusChangeDto activityStatusChangeDto, MoFangUser moFangUser) throws ServiceException {
        //更新数据库
        activityService.activityOfflineWrapper(activityStatusChangeDto, moFangUser);
        //更新缓存
        activityService.updateActivityAllCache(activityStatusChangeDto.getCode(), activityStatusChangeDto.getVersion());
        return true;
    }

    @JsonBody(exConverter = RequestParamException.class)
    @GetMapping("/autoOffline")
    public Boolean autoOffline() throws ServiceException {
        activityService.autoOffline();
        return true;
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/saveDraft")
    @QInterfaceDoc(define = "保存草稿信息", type = "http", desc = "保存草稿信息", scene = "保存草稿信息")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Integer")})
    public Integer saveDraft(@RequestBody ActivityUpdateDto activityUpdateDto, MoFangUser moFangUser) throws ServiceException {
        return activityService.saveDraft(activityUpdateDto, moFangUser);
    }

    /**
     * 审批提交
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/approveSubmit")
    @QInterfaceDoc(define = "活动提交审批", type = "http", desc = "活动提交审批", scene = "活动提交审批")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean approveSubmit(@RequestBody ActivityUpdateDto activityUpdateDto, MoFangUser moFangUser) throws ServiceException {
        return activityService.submitActivity(activityUpdateDto, moFangUser);
    }

    @PostMapping("/revokeAudit")
    @JsonBody(exConverter = RequestParamException.class)
    @QInterfaceDoc(define = "撤销审核", type = "http", desc = "撤销审核", scene = "撤销审核")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "true:撤销成功", bindValueType = "java.lang.Boolean")})
    public boolean revokeAudit(@RequestBody RevokeAuditDto revokeAuditDto, MoFangUser moFangUser) throws ServiceException {
        return activityService.revokeAudit(revokeAuditDto, moFangUser);
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/triggerMsg/{activityCode}/{version}")
    public Boolean triggerMsg(@PathVariable("activityCode") String activityCode, @PathVariable("version") Integer version) throws ServiceException {
        Message message = messageProducer.generateMessage(subjectflight);
        message.setProperty("activityCode", activityCode);
        message.setProperty("version", version);
        messageProducer.sendMessage(message);
        return true;
    }


    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/create")
    @QInterfaceDoc(define = "新建活动接口", type = "http", desc = "新建活动接口", scene = "新建活动接口")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public ActivityDetailVo create(@Validated @RequestBody ActivityCreateDto activityCreateDto, MoFangUser moFangUser) throws ServiceException {
        return activityService.create(activityCreateDto, moFangUser);
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/update/activity/baseInfo")
    @QInterfaceDoc(define = "更新活动基本信息", type = "http", desc = "更新活动基本信息", scene = "更新活动基本信息")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean updateActivityBaseInfo(@Validated @RequestBody ActivityCreateDto activityCreateDto, MoFangUser moFangUser) throws ServiceException {
        return activityService.updateActivityBaseInfo(activityCreateDto, moFangUser);
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/versionQuery")
    @QInterfaceDoc(define = "活动版本列表查询", type = "http", desc = "活动版本列表查询", scene = "活动版本列表查询")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.model.vo.ActivityDetailVoPageVo")})
    public ActivityDetailVoPageVo versionQuery(@Validated @RequestBody ActivityVersionQueryParamDto activityVersionQueryParamDto) throws ServiceException, IOException {
        return activityService.versionQuery(activityVersionQueryParamDto);
    }


    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/rollback")
    @QInterfaceDoc(define = "活动版本回滚", type = "http", desc = "活动版本回滚", scene = "活动版本回滚")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean rollback(@Validated @RequestBody ActivityRollbackDto activityRollbackDto, MoFangUser moFangUser) throws ServiceException {
        //更新数据库
        PromoteActivityHistoryDomain activityHistoryDomain = activityService.rollback(activityRollbackDto, moFangUser);
        //更新缓存
        activityService.updateActivityAllCache(activityRollbackDto.getCode(), activityRollbackDto.getVersion());
        activityService.updateActivityAllCache(activityHistoryDomain.getCode(), activityHistoryDomain.getVersion());
        return true;
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/updateWhiteListConfig")
    @QInterfaceDoc(define = "更新白名单配置", type = "http", desc = "更新白名单配置", scene = "更新白名单配置")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean updateWhiteListConfig(@Validated @RequestBody ActivityWhiteListConfigDto configDto, MoFangUser moFangUser) throws ServiceException {
        //更新数据库
        activityService.updateWhiteListConfigWrapper(configDto, moFangUser);
        //更新活动缓存
        activityService.updateActivityAllCache(configDto.getActivityCode(), configDto.getVersion());
        return true;
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/getAvailableActivityStr/{posCode}")
    public String[] getActivityAvailableActivityList(@PathVariable("posCode") String posCode) throws ServiceException {
        return activityService.getAvailableActivitiesConfig(posCode, false);
    }


    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/updateActivityGray")
    @QInterfaceDoc(define = "更新灰度配置", type = "http", desc = "更新灰度配置", scene = "更新灰度配置")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.lang.Boolean")})
    public Boolean updateActivityGray(@Validated @RequestBody ActivityGrayUpdateDto grayUpdateDto, MoFangUser moFangUser) throws ServiceException {
        //更新数据库
        activityService.updateActivityGrayWrapper(grayUpdateDto, moFangUser);
        //更新缓存
        activityService.updateActivityAllCache(grayUpdateDto.getActivityCode(), grayUpdateDto.getVersion());
        return true;
    }

    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/list")
    @QInterfaceDoc(define = "活动列表查询", type = "http", desc = "活动列表查询", scene = "活动列表查询")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "com.qunar.marketing.resource.platform.position.model.vo.ActivityDetailVoPageVo")})
    public ActivityDetailVoPageVo list(@Validated @RequestBody ActivityListQueryParamDto listQueryParamDto) throws ServiceException {
        return activityService.list(listQueryParamDto);
    }

    @JsonBody(exConverter = RequestParamException.class)
    @GetMapping("/identityList")
    @QInterfaceDoc(define = "身份列表", type = "http", desc = "身份列表", scene = "身份列表")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.util.Map")})
    public Map<String, String> identityList() throws ServiceException {
        return IdentityStrategyConfig.identityDescMap;
    }

    @JsonBody(exConverter = RequestParamException.class)
    @GetMapping("/bucketList")
    @QInterfaceDoc(define = "桶列表", type = "http", desc = "桶列表", scene = "桶列表")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({@QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"), @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"), @QResponseDoc(bindValueName = "data", description = "数据", bindValueType = "java.util.List")})
    public List<String> bucketList(@RequestParam("testCode") String testCode) throws ServiceException {
        return ActivityService.querySlotList(testCode);
    }

    @PostMapping("/addWhite")
    @JsonBody(exConverter = RequestParamException.class)
    @QInterfaceDoc(define = "添加白名单", type = "http", desc = "添加白名单", scene = "添加白名单")
    @QResponse(code = 0, message = "成功")
    @QResponseDocs({
            @QResponseDoc(bindValueName = "status", description = "状态码", bindValueType = "Integer"),
            @QResponseDoc(bindValueName = "message", description = "状态提示", bindValueType = "String"),
            @QResponseDoc(bindValueName = "data", description = "是否保存成功", bindValueType = "Integer")
    })
    public Integer addWhiteUser(@Validated @RequestBody WhiteUserParam whiteUserParam, MoFangUser moFangUser) throws Exception {
        return whiteUserService.addWhiteUser(whiteUserParam, moFangUser);
    }


    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/replace/option/load")
    public List<ReplaceStrategyOptionDTO> replaceOptionLoad(@RequestBody @Validated ReplaceOptionLoadRequest request) throws ServiceException {
        return activityService.replaceOptionLoad(request.getActivityCode(), request.getReplaceFields());
    }

    @PostMapping("/uploadFile")
    @JsonBody(exConverter = RequestParamException.class)
    @QInterfaceDoc(define = "上传文件", type = "http", desc = "上传文件", scene = "上传文件")
    @QResponse(code = 0, message = "成功")
    public String uploadFile(@RequestParam(value = "activityFile") MultipartFile mpf) throws Exception {
        if (StringUtils.isBlank(mpf.getOriginalFilename())) {
            throw new ServiceException(ErrorEnum.FILE_NAME_INVALID.getCode(), ErrorEnum.FILE_NAME_INVALID.getMessage());
        }
        if (mpf.getSize() > defaultMaxFileSize) {
            throw new ServiceException(ErrorEnum.FILE_SIZE_EXCEED.getCode(), ErrorEnum.FILE_SIZE_EXCEED.getMessage());
        }
        return activityService.uploadFile(multipartFileToFile(mpf));
    }


    private File multipartFileToFile(MultipartFile file) throws IOException {
        File convFile = File.createTempFile("mktRes-", file.getOriginalFilename());
        convFile.createNewFile();
        FileOutputStream fos = new FileOutputStream(convFile);
        fos.write(file.getBytes());
        fos.close();
        return convFile;
    }

    @JsonBody(exConverter = RequestParamException.class)
    @GetMapping("/schema")
    public FrontModuleVo schema(@RequestParam String positionCode, @RequestParam String activityCode) {
        return activityService.findSchemaForFront(positionCode, activityCode);
    }

    /**
     * 对资源位下的活动顺序进行变动
     *
     * @param resourceCode 资源位code
     * @param activityCode 活动code
     * @param type         调整顺序类型  0：降序 1：升序
     * @param moFangUser   当前用户
     * @return 操作结果
     */
    @JsonBody
    @RequestMapping("/changeSort")
    public boolean changeSort(String resourceCode, String activityCode, int type, MoFangUser moFangUser) throws ServiceException {
        return activityService.changeSort(resourceCode, activityCode, type, moFangUser);
    }


}
