package com.qunar.marketing.resource.platform.position.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.JavaType;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.google.common.base.CaseFormat;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.datateam.abtest.cache.ABCacheManager;
import com.qunar.datateam.abtest.entities.ExpVersion;
import com.qunar.datateam.abtest.entities.Experiment;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.api.RedisLockTemplate;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.invoker.OaAuditInvoker;
import com.qunar.marketing.resource.platform.common.model.MoFangUser;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.common.support.SystemCacheManager;
import com.qunar.marketing.resource.platform.common.util.OssUtils;
import com.qunar.marketing.resource.platform.manager.service.ResourceManagerCommonService;
import com.qunar.marketing.resource.platform.position.config.ReplaceStrategyOptionConfig;
import com.qunar.marketing.resource.platform.position.config.ResourceModuleConfig;
import com.qunar.marketing.resource.platform.position.demo.ActionExpression;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.RuleExpression;
import com.qunar.marketing.resource.platform.position.domain.*;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.engine.StrategyContainer;
import com.qunar.marketing.resource.platform.position.engine.vo.ActivityHistoryCacheInfo;
import com.qunar.marketing.resource.platform.position.enums.*;
import com.qunar.marketing.resource.platform.position.event.NocEvent;
import com.qunar.marketing.resource.platform.position.mapper.PromoteActivityHistoryActivityMapper;
import com.qunar.marketing.resource.platform.position.model.FrontModuleVo;
import com.qunar.marketing.resource.platform.position.model.FrontOptionData;
import com.qunar.marketing.resource.platform.position.model.Schema;
import com.qunar.marketing.resource.platform.position.model.UpdateStatusParam;
import com.qunar.marketing.resource.platform.position.model.dto.*;
import com.qunar.marketing.resource.platform.position.model.vo.ActivityDetailVoPageVo;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.render.AbstractStaticContentRender;
import com.qunar.marketing.resource.platform.position.service.status.StatusUpdateService;
import com.qunar.marketing.resource.platform.utils.ApplicationUtil;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.elasticsearch.common.util.set.Sets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import qunar.tc.oss.InvalidNameException;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.tc.qmq.Message;
import qunar.tc.qmq.MessageProducer;
import tk.mybatis.mapper.entity.Example;
import tk.mybatis.mapper.util.Sqls;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.qunar.marketing.resource.platform.common.enums.ErrorEnum.PARAM_VALID_ERROR;
import static com.qunar.marketing.resource.platform.common.enums.ErrorEnum.SYSTEM_ERROR;
import static com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum.APPROVING;
import static com.qunar.marketing.resource.platform.position.enums.StatusUpdateEnum.ACTIVE;


/**
 * @author yunhe.wei
 */
@Slf4j
@Service
public class ActivityService {

    @QMapConfig(value = "pos_activity_config.properties", key = "resource.activity.db.query.switch", defaultValue = "false")
    private Boolean resourceActivityDbQuerySwitch;

    @QMapConfig(value = "pos_activity_config.properties", key = "resource.activity.new.allow.ur.threshold", defaultValue = "3")
    private int allowUrThreshold;

    @Autowired
    private GobrsFacade gobrsFacade;

    @Resource
    Map<String, StatusUpdateService> stringStatusUpdateServiceMap;

    @Resource
    private RedisManager redisManager;
    @Resource
    private SystemCacheManager systemCacheManager;

    @Resource
    private MessageProducer producer;

    @Autowired
    private ResourcePositionService resourcePositionService;

    @Autowired
    OaAuditInvoker oaAuditInvoker;

    @Resource
    private MybatisManager mybatisManager;

    @Resource
    private PromoteActivityHistoryActivityMapper promoteActivityHistoryActivityMapper;

    @Resource
    private ResourceManagerCommonService resourceManagerCommonService;

    @QMapConfig(value = "resource.properties", key = "lockActivityUpdateStatusTimeOut", defaultValue = "5000")
    private static int lockActivityUpdateStatusTimeOut;

    /**
     * 定义白名单，用来过滤白名单中，除了素材名称其他字段都是空的记录
     * 配置方式：资源位code1#活动code1,资源位code2#活动code2
     * 例如：wx_coupon_banner#appletCouponBar
     */
    @QMapConfig(value = "resource.properties", key = "validate_empty_set", defaultValue = "")
    private static Set<String> validateEmptySet;

    private static final String MATERIAL_NAME = "materialName";

    @Value("user.operation.update.resource.redis_retry")
    private String subject;

    @QMapConfig(value = "resource.properties", key = "needDbBackup", defaultValue = "false")
    private static boolean needDbBackup;

    @QMapConfig(value = "resource.properties", key = "check_not_filter_filed", defaultValue = "materialName,couponCode,frontCouponUrl")
    public static Set<String> checkNotFilterField;

    @QMapConfig(value = "resource.properties", key = "default_activity_priority", defaultValue = "10000")
    private static int DEFAULT_ACTIVITY_PRIORITY;

    /**
     * 更新活动状态
     *
     * @return 是否成功
     * @throws ServiceException 业务异常
     */
    public Boolean updateStatusLock(UpdateStatusDto updateStatusDto, MoFangUser moFangUser) throws ServiceException {
        // 加分布式锁 一个活动同一时间只能有一个线程在修改
        String lockKey = "ACTIVITY_UPDATE_STATUS_" + updateStatusDto.getCode();
        UpdateStatusParam updateStatusParam = UpdateStatusParam.builder()
                .moFangUser(moFangUser)
                .code(updateStatusDto.getCode())
                .type(updateStatusDto.getUpdateStatus())
                .version(updateStatusDto.getVersion())
                .activityStatusEnum(updateStatusDto.getTargetActivityStatusEnum())
                .updateReason(updateStatusDto.getUpdateReason()).build();
        return new RedisLockTemplate<UpdateStatusParam, Boolean>() {

            @SneakyThrows
            @Override
            public Boolean process(UpdateStatusParam updateStatusParam) {
                return updateStatus(updateStatusParam);
            }


            @SneakyThrows
            @Override
            public Boolean notGetLockProcess(UpdateStatusParam updateStatusParam) {
                QMonitor.recordOne("activity_update_status_repeat_operation");
                throw new ServiceException(ErrorEnum.REPEAT_OPERATION.getCode(), ErrorEnum.REPEAT_OPERATION.getMessage());
            }
        }.redisLockReturn(redisManager.getSedis3(), lockKey, lockActivityUpdateStatusTimeOut, updateStatusParam);
    }

    /**
     * 从缓存或者数据库得到当前活动以及活动策略 TODO 业务日志 过滤前后
     */
    public Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> getRuntimeAvailableActivityDomains(String poscode, String userIdentifierStr, String whiteListIdentification) {
        //找到对应已上线或者灰度中的历史版本信息
        Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> pendingLists = getOnlineActivitiesWithBackup(poscode);
        //白名单以及灰度过滤
        return filterByActivityConfig(pendingLists, userIdentifierStr, whiteListIdentification);
    }

    private Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> filterByActivityConfig(Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> pendingLists, String userIdentifierStr, String whiteListIdentification) {
        Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> result = new HashMap<>();
        for (Map.Entry<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> cacheInfo : pendingLists.entrySet()) {
            PromoteActivityHistoryDomain activityHistoryDomain = cacheInfo.getKey();
            boolean grayCheckOk = grayCheck(userIdentifierStr, activityHistoryDomain, whiteListIdentification);
            boolean onlineCheckOk = onlineCheck(activityHistoryDomain);
            boolean checkOk = grayCheckOk || onlineCheckOk;
            if (checkOk) {
                log.info("当前活动版本被命中: activityCode:{} version:{} onlineCheckOK:{} grayCheckOK:{}", activityHistoryDomain.getCode(), activityHistoryDomain.getVersion(), onlineCheckOk, grayCheckOk);
                ActivityStatusEnum validStatus = ActivityStatusEnum.getEnumByCode(activityHistoryDomain.getStatus());
                //灰度中活动优先投放
                if (validStatus == ActivityStatusEnum.GRAY) {
                    result.put(activityHistoryDomain, cacheInfo.getValue());
                } else {
                    //之前的数据不存在的情况下， 才存入
                    result.put(activityHistoryDomain, cacheInfo.getValue());
                }
            } else {
                log.info("当前活动版本被忽略: activityCode:{} version:{} ", activityHistoryDomain.getCode(), activityHistoryDomain.getVersion());
            }
        }
        return result;
    }

    private static boolean onlineCheck(PromoteActivityHistoryDomain activityHistoryDomain) {
        ActivityStatusEnum validStatus = ActivityStatusEnum.getEnumByCode(activityHistoryDomain.getStatus());
        if (validStatus != ActivityStatusEnum.ONLINE) {
            return false;
        }
        if (activityHistoryDomain.getStartTime() != null && activityHistoryDomain.getEndTime() != null) {
            //当前时间与两端的时间比较.
            Date now = new Date();
            Boolean ok = now.getTime() >= activityHistoryDomain.getStartTime().getTime() && now.getTime() <= activityHistoryDomain.getEndTime().getTime();
            if (!ok) {
                log.info("当前时间不在活动有效开始结束时间内. activityCode:{} version:{} now:{} startTime:{} endTime:{}", activityHistoryDomain.getCode(), activityHistoryDomain.getVersion(), now, activityHistoryDomain.getStartTime(), activityHistoryDomain.getEndTime());
            }
            return ok;
        }
        return false;
    }


    private static boolean grayCheck(String userIdentitierStr, PromoteActivityHistoryDomain activityHistoryDomain, String whiteListIdentification) {
        ActivityStatusEnum validStatus = ActivityStatusEnum.getEnumByCode(activityHistoryDomain.getStatus());
        if (validStatus != ActivityStatusEnum.GRAY) {
            return false;
        }
        //白名单判断 --白名单
        String whiteList = activityHistoryDomain.getWhiteList();
        if (StringUtils.isNotBlank(whiteList)) {
            boolean inWhiteList = Lists.newArrayList(whiteList.split(",")).contains(whiteListIdentification);
            if (inWhiteList) {
                return true;
            }
            log.info("当前客户标识Id:{} 不在白名单内 activityCode:{} version:{}", userIdentitierStr, activityHistoryDomain.getCode(), activityHistoryDomain.getVersion());
        }
        //灰度判断
        if (StringUtils.isBlank(userIdentitierStr)) {
            return false;
        }
        int shutNumber = Math.abs(userIdentitierStr.hashCode() % 100);
        if (shutNumber < activityHistoryDomain.getGrayRate()) {
            QMonitor.recordOne("user_shunt_grayscale_version");
            return true;
        }
        log.info("当前客户标识Id:{} 不在灰度内 activityCode:{} version:{} gray:{}", userIdentitierStr, activityHistoryDomain.getCode(), activityHistoryDomain.getVersion(), activityHistoryDomain.getGrayRate());
        return false;
    }

    private static Integer getLastTwoNumber(Long inputNum) {
        String tempNumber = "00" + inputNum;
        return Integer.parseInt(tempNumber.substring(tempNumber.length() - 2, tempNumber.length()));
    }

    /**
     * 得到当前资源位可用的活动数据  TODO 超时-》db ; null,配置走db
     * * pos-> 1,2
     * * 1->cache -> db
     * * 2-> cahe -b
     */
    public Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> getOnlineActivitiesWithBackup(String posCode) {
        //TODO 用set形，待优化
        String[] activitiesVersions = getAvailableActivitiesConfig(posCode, needDbBackup);//list
        if (activitiesVersions == null || activitiesVersions.length == 0) {
            log.info("resource_runtime_position_activities_cache_value_empty posCode:{}", posCode);
            QMonitor.recordOne("resource_runtime_position_activities_cache_value_empty", ImmutableMap.of("posCode", posCode));
            return Collections.emptyMap();
        }
        return getActivityCacheInfosWithBackUp(activitiesVersions);
    }

    public static String getActivityCacheKey(String activityCode, Integer activityVersion) {
        return "activity_" + activityCode + "_" + activityVersion;
    }

    private static String getActivityCode(String activityVersionKey) {
        return activityVersionKey.split("_")[1];
    }

    private static Integer getActivityVersion(String activityVersionKey) {
        return Integer.parseInt(activityVersionKey.split("_")[2]);
    }

    public static String getActivityListStrKey(String posCode) {
        return "activityList_" + posCode;
    }

    public Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> getActivityCacheInfosWithBackUp(String... versionKeys) {
        Map<PromoteActivityHistoryDomain, List<PromoteActivityStrategyHistoryDomain>> result = new HashMap<>();
        for (String activityKey : versionKeys) {
            ActivityHistoryCacheInfo activityHistoryCacheInfo = getActivityCacheInfoByKey(activityKey, resourceActivityDbQuerySwitch);
            if (activityHistoryCacheInfo != null) {
                result.put(activityHistoryCacheInfo.getActivityHistoryDomain(), activityHistoryCacheInfo.getStrategyHistoryDomains());
            }
        }
        return result;
    }

    public ActivityHistoryCacheInfo getActivityCache(String activityCode, Integer activityVersion, boolean dbBackUp) {
        String activityKey = getActivityCacheKey(activityCode, activityVersion);
        return getActivityCacheInfoByKey(activityKey, dbBackUp);
    }


    private ActivityHistoryCacheInfo getActivityCacheInfoByKey(String activityKey, boolean dbBackUp) {
        String cacheInfoStr = systemCacheManager.get(activityKey);//寻找Middle , 评估一下各个字段的总体大小;
        if (StringUtils.isNotBlank(cacheInfoStr)) {
            return JsonUtils.fromJson(cacheInfoStr, ActivityHistoryCacheInfo.class);
        }
        QMonitor.recordOne("resource_runtime_activity_cache_info_miss");
        log.info("resource_runtime_activity_cache_info_miss activityKey:{}, dbBackUp:{}", activityKey, dbBackUp);
        if (dbBackUp) {
            //兜底逻辑
            return runtimeActivityCacheInfoBackUp(activityKey);
        }
        return null;
    }

    /**
     * 实时投放活动信息查询兜底逻辑
     */
    public ActivityHistoryCacheInfo runtimeActivityCacheInfoBackUp(String activityKey) {
        //TODO 是否需要兜底。 总的兜底开关,也可以考虑按照活动维度配置是否需要查询db的兜底逻辑
        QMonitor.recordOne("resource_runtime_activity_history_cache_miss");
        String activityCode = getActivityCode(activityKey);
        Integer activityVersion = getActivityVersion(activityKey);
        ActivityHistoryCacheInfo target = buildCheInfoFromDb(activityCode, activityVersion);
        if (target != null) {
            return target;
        }
        QMonitor.recordOne("resource_runtime_activity_backup_null_error");
        return null;
    }


    /**
     * 返回对应的机构方式
     */
    public String[] getAvailableActivitiesConfig(String poscode, Boolean needBackUp) {
        //从cache获取poscode 对应的可用活动列表配置字符串
        //将字符串分割并返回
        String posKey = getActivityListStrKey(poscode);
        String config = systemCacheManager.get(posKey);
        //查询数据库，并然后返回
        if (config != null && config.length() != 0) {
            return config.split(",");//直接存储数组
        }
        QMonitor.recordOne("resource_runtime_position_available_activities_config_str_cache_miss");
        if (!needBackUp) {
            return null;
        }
        //兜底逻辑 TODO: 是否数据库兜底，要通过开关控制
        String[] resultArr = getOnlineActivityVersionKeysFromDb(poscode);
        log.info("resource_runtime_position_available_activities_config_str_cache_miss posCode:{}, value:{}", poscode, JsonUtils.toJson(resultArr));
        return resultArr;
    }

    public Boolean updateStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        Integer type = updateStatusParam.getType();
        // 活动变更才设置素材信息
        if (type.equals(ACTIVE.getCode())) {
            PromoteActivityHistoryDomain promoteActivityHistoryDomain = selectOnePromoteActivityHistoryActivity(PromoteActivityHistoryDomain.builder().code(updateStatusParam.getCode()).version(updateStatusParam.getVersion()).build());
            if (promoteActivityHistoryDomain == null) {
                log.error("update_status_error code:{} version:{},targetActivityStatusEnum:{}", updateStatusParam.getCode(), updateStatusParam.getVersion(), JsonUtils.toJson(updateStatusParam.getActivityStatusEnum()));
                QMonitor.recordOne("update_status_error");
                throw new ServiceException(ErrorEnum.GET_AUDIT_TASK_FAILED_BY_FLOW_ID.getCode(), ErrorEnum.GET_AUDIT_TASK_FAILED_BY_FLOW_ID.getMessage());
            }
            log.info("更新状态时 活动信息:{}", JsonUtils.toJson(promoteActivityHistoryDomain));
            updateStatusParam.setPromoteActivityHistoryDomain(promoteActivityHistoryDomain);
        }
        // 根据变更状态调用策略类
        StatusUpdateService statusUpdateService = stringStatusUpdateServiceMap.get(updateStatusParam.getActivityStatusEnum().getServiceName());
        if (statusUpdateService == null) {
            log.error("get_status_service_error promoteActivityHistoryDomain:{},targetActivityStatusEnum:{}", JsonUtils.toJson(updateStatusParam.getPromoteActivityHistoryDomain()), JsonUtils.toJson(updateStatusParam.getActivityStatusEnum()));
            QMonitor.recordOne("get_status_service_error");
            throw new ServiceException(ErrorEnum.GET_AUDIT_TASK_FAILED_BY_FLOW_ID.getCode(), ErrorEnum.GET_AUDIT_TASK_FAILED_BY_FLOW_ID.getMessage());
        }
        //更新资源位最后修改人
        resourcePositionService.updateResourceUpdater(updateStatusParam.getCode(), updateStatusParam.getMoFangUser());
        try {
            return statusUpdateService.updateStatus(updateStatusParam);
        } catch (ServiceException serviceException) {
            QMonitor.recordOne("activity_update_status_service_error_" + serviceException.getStatus());
            log.error("活动更新状态业务异常，参数：{}", JsonUtils.toJson(updateStatusParam), serviceException);
            throw new ServiceException(serviceException.getStatus(), serviceException.getMessage());
        } catch (Throwable e) {
            QMonitor.recordOne("activity_update_status_error");
            log.error("活动更新状态异常，参数：{}", JsonUtils.toJson(updateStatusParam), e);
        }
        return false;
    }

    /**
     * 每个活动只能存在一个草稿版本
     */
    private Integer checkDraft(String code, Integer version) {
        // 查询code是否存在草稿版本
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("code", code).andIn("status", Lists.newArrayList(ActivityStatusEnum.DRAFT.getCode(), APPROVING.getCode(), ActivityStatusEnum.SUCCESS.getCode(), ActivityStatusEnum.GRAY.getCode()));

        List<PromoteActivityHistoryDomain> promoteActivityHistoryDomains = mybatisManager.selectActivityHistoryByExample(example);
        if (CollectionUtils.isEmpty(promoteActivityHistoryDomains)) {
            return null;
        }
        // 版本不存在
        if (version == null && CollectionUtils.isNotEmpty(promoteActivityHistoryDomains)) {
            return promoteActivityHistoryDomains.get(0).getVersion();
        }
        // 版本存在 看是否存在其他的版本草稿版本的信息
        List<PromoteActivityHistoryDomain> collect = promoteActivityHistoryDomains.stream().filter(s -> !s.getVersion().equals(version)).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(collect)) {
            return null;
        }
        return collect.get(0).getVersion();
    }

    public PromoteActivityHistoryDomain checkAndSaveDraft(ActivityUpdateDto activityUpdateDto, MoFangUser moFangUser) throws ServiceException {
        ResourcePositionDomain positionDomain = mybatisManager.selectResourcePositionByCode(activityUpdateDto.getResourceCode());
        if (positionDomain == null) {
            throw new ServiceException(ErrorEnum.RESOURCE_CODE_NOT_EXITS.getCode(), ErrorEnum.RESOURCE_CODE_NOT_EXITS.getMessage());
        }
        // 版本校验
        Integer draftVersion = this.checkDraft(activityUpdateDto.getCode(), activityUpdateDto.getVersion());

        if (draftVersion != null) {
            throw new ServiceException(ErrorEnum.EXITS_DRAFT_VERSION.getCode(), ErrorEnum.EXITS_DRAFT_VERSION.getMessage() + draftVersion);
        }

        ResourceTypeEnum resourceTypeEnum = ResourceTypeEnum.getEnumByCode(activityUpdateDto.getStaticContentType());
        AbstractStaticContentRender<ContentCommonConfigVo> render = AbstractStaticContentRender.getRenderByCode(resourceTypeEnum.getCode());
        JSONArray materialsList = new JSONArray();
        Map<String, JSONObject> nameToMaterial = Maps.newHashMap();
        JSONArray activityMaterials = activityUpdateDto.getActivityMaterials();
        //把前端传过来的素材池做初步处理，把名字塞到content里面去
        for (int i = 0; i < activityMaterials.size(); i++) {
            try {
                JSONObject jsonObject = activityMaterials.getJSONObject(i);
                JSONObject contentObject = jsonObject.getJSONObject("content");
                if (contentObject == null) {
                    continue;
                }
                String name = jsonObject.getString("name");
                contentObject.put(MATERIAL_NAME, name);
                materialsList.add(contentObject);
                nameToMaterial.put(name, contentObject);
            } catch (Exception e) {
                log.error("get json error:", e);
                QMonitor.recordOne("get_json_error");
            }
        }
        //素材名字不能重复：把那些没有内容的素材去掉，剩下的素材如果发现map size 和 activityMaterials size不一致，则说明有重复名字
        long count = activityMaterials.stream().filter(x -> ((Map) x).get("content") != null).count();
        if (nameToMaterial.size() != count) {
            throw ServiceException.buildException(ErrorEnum.MATERIAL_NAME_EXIST.getCode(), ErrorEnum.MATERIAL_NAME_EXIST.getMessage());
        }

        // 校验素材参数
        Schema schema = ResourceModuleConfig.findSchema(activityUpdateDto.getResourceCode(), activityUpdateDto.getCode(), activityUpdateDto.getStaticContentType());
        if (schema == null) {
            throw new ServiceException(ErrorEnum.SCHEMA_NOT_EXIST.getCode(), ErrorEnum.SCHEMA_NOT_EXIST.getMessage() + ":" + activityUpdateDto.getStaticContentType());
        }
        // 校验素材参数
        String errorMsg = render.checkMngContentConfig(activityUpdateDto.getDisplayType(), schema, materialsList);
        if (StringUtils.isNotBlank(errorMsg)) {
            throw new ServiceException(ErrorEnum.ACTIVITY_CONTENT_STRATEGY_CONFIG_ERROR.getCode(), ErrorEnum.ACTIVITY_CONTENT_STRATEGY_CONFIG_ERROR.getMessage() + ":" + errorMsg);
        }

        Integer nowVersion = activityUpdateDto.getVersion();
        //如果基于当前信息
        if (nowVersion == null) {
            nowVersion = preCreateVersion(activityUpdateDto, moFangUser);
        }

        //check 仅仅活动的版本信息;
        PromoteActivityHistoryDomain domain = getOneByActivityCodeAndVersion(activityUpdateDto.getCode(), nowVersion);
        if (domain == null) {
            throw new ServiceException(ErrorEnum.ACTIVITY_NOT_EXIST.getCode(), ErrorEnum.ACTIVITY_NOT_EXIST.getMessage());
        }
        if (ActivityStatusEnum.DRAFT != ActivityStatusEnum.getEnumByCode(domain.getStatus())) {
            throw new ServiceException(ErrorEnum.ACTIVITY_NOT_DRAFT_STATUS.getCode(), ErrorEnum.ACTIVITY_NOT_DRAFT_STATUS.getMessage());
        }

        //设置数据库开始更新
        domain.setPriority(activityUpdateDto.getPriority());
        Integer preVersion = activityUpdateDto.getPreVersion();
        if (preVersion != null) {
            PromoteActivityHistoryDomain historyDomain = getOneByActivityCodeAndVersion(activityUpdateDto.getCode(), preVersion);
            domain.setPriority(historyDomain.getPriority());
            domain.setStartTime(historyDomain.getStartTime());
            domain.setEndTime(historyDomain.getEndTime());
        }

        // 活动名称、负责人从活动表中查出
        PromoteActivityDomain activity = mybatisManager.getActivity(activityUpdateDto.getCode(), activityUpdateDto.getResourceCode());
        domain.setName(activity.getName());
        domain.setResponsiblePerson(activity.getResponsiblePerson());
        domain.setLastModifier(moFangUser.getUserId());
        domain.setUpdateTime(new Date());
        domain.setPreVersion(activityUpdateDto.getPreVersion());
        domain.setGrayRate(0);
        domain.setWhiteList("");
        domain.setWhiteListConfig("");
        domain.setVersion(nowVersion);
        domain.setStatus(ActivityStatusEnum.DRAFT.getCode());

        //更新策略版本信息
        List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains = new ArrayList<>();
        Date now = new Date();
        for (ActivityStrategyUpdateDto strategyUpdateDto : activityUpdateDto.getStrategyUpdateDtos()) {
            PromoteActivityStrategyHistoryDomain strategyHistoryDomain = new PromoteActivityStrategyHistoryDomain();

            // 校验与预处理人群信息
            if (Objects.nonNull(strategyUpdateDto.getCrowdCondition())) {
                validAndPreProcessCrowdConditionsInfo(strategyUpdateDto.getCrowdCondition());
            }

            strategyHistoryDomain.setCrowdConfig(JsonUtils.toJson(strategyUpdateDto.getCrowdCondition()));
            strategyHistoryDomain.setActivityVersion(domain.getVersion());
            strategyHistoryDomain.setDisplayType(StringUtils.defaultIfEmpty(activityUpdateDto.getDisplayType(), ""));
            strategyHistoryDomain.setActivityCode(domain.getCode());
            strategyHistoryDomain.setStaticType(StringUtils.defaultIfEmpty(activityUpdateDto.getStaticContentType(), ""));
            strategyHistoryDomain.setPriority(strategyUpdateDto.getPriority());
            strategyHistoryDomain.setRotationInterval(strategyUpdateDto.getRotationInterval());
            strategyHistoryDomain.setGroupBackUpImage(strategyUpdateDto.getGroupBackUpImage());
            strategyHistoryDomain.setJumpType(strategyUpdateDto.getJumpType());
            strategyHistoryDomain.setJumpUrl(strategyUpdateDto.getJumpUrl());

            strategyHistoryDomain.setRuleConfig(JsonUtils.toJson(strategyUpdateDto.getRuleExpression()));
            strategyHistoryDomain.setActionConfig(JsonUtils.toJson(strategyUpdateDto.getActionExpression()));

            strategyHistoryDomain.setCreateTime(now);
            strategyHistoryDomain.setUpdateTime(now);
            strategyHistoryDomain.setCreator(moFangUser.getUserId());
            strategyHistoryDomain.setLastModifier(moFangUser.getUserId());

            List<JSONObject> contentConfigs = Optional.ofNullable(strategyUpdateDto.getStaticContent()).orElse(Collections.emptyList()).stream()
                    .map(x -> nameToMaterial.get(x))
                    .filter(Objects::nonNull)
                    .filter(x -> filterEmptyRecord(activityUpdateDto.getResourceCode(), activityUpdateDto.getCode(), x))
                    .collect(Collectors.toList());
            // 添加素材ID
            strategyHistoryDomain.setContentConfig(JsonUtils.toJson(contentConfigs));
            strategyHistoryDomains.add(strategyHistoryDomain);
        }
        //删除版本信息然后再插入所有的版本信息; // TODO 通过version是否为null进行update或insert不行吗？
        mybatisManager.deleteByActivityIdAndVersion(domain.getCode(), domain.getVersion());

        mybatisManager.updateByPrimaryKeySelective(domain);
        for (PromoteActivityStrategyHistoryDomain strategyHistoryDomain : strategyHistoryDomains) {
            mybatisManager.insert(strategyHistoryDomain);
        }
        saveOrUpdateMaterials(activityMaterials, domain, activityUpdateDto.getStaticContentType());

        //更新资源位最后修改人
        resourcePositionService.updateResourceUpdater(activityUpdateDto.getCode(), moFangUser);
        return domain;
    }

    //过滤掉白名单中除了素材名字，每个字段都为空的记录
    private boolean filterEmptyRecord(String resourceCode, String activityCode, JSONObject jsonObject) {
        boolean contains = validateEmptySet.contains(String.format("%s#%s", resourceCode, activityCode));
        if (!contains) {
            return true;
        }
        for (Map.Entry entry : jsonObject.entrySet()) {
            if (!MATERIAL_NAME.equals(entry.getKey()) && entry.getValue() != null && StringUtils.isNotBlank(entry.getValue().toString())) {
                return true;
            }
        }
        log.info("filterEmptyRecord exclude resourceCode:{},activityCode:{},jsonObject:{}", resourceCode, activityCode, jsonObject);
        return false;
    }

    private void saveOrUpdateMaterials(JSONArray activityMaterials, PromoteActivityHistoryDomain activityHistory, String staticContentType) {
        if (activityMaterials == null) {
            return;
        }
        List<ActivityMaterialDomain> oldMaterials = findMaterials(activityHistory.getResourceCode(), activityHistory.getCode(), activityHistory.getVersion());
        List<ActivityMaterialDomain> newMaterialDomains = buildMaterials(activityMaterials, activityHistory, staticContentType);
        if (CollectionUtils.isNotEmpty(oldMaterials)) {
            Set<Long> oldIds = oldMaterials.stream().map(ActivityMaterialDomain::getId).collect(Collectors.toSet());
            Set<Long> ids = newMaterialDomains.stream().map(ActivityMaterialDomain::getId).filter(Objects::nonNull).collect(Collectors.toSet());
            oldIds.removeAll(ids);//剩下的就是多余的记录,去掉多余记录,后面只管更新或者创建
            if (CollectionUtils.isNotEmpty(oldIds)) {
                mybatisManager.deleteByMaterialIds(oldIds);
            }
        }

        List<ActivityMaterialDomain> needUpdateMaterials = Lists.newArrayList();
        for (ActivityMaterialDomain newMaterialDomain : newMaterialDomains) {
            if (newMaterialDomain.getId() != null) {//老数据，有修改过才更新
                ActivityMaterialDomain oldMaterialDomain = oldMaterials.stream().filter(x -> Objects.equals(x.getId(), newMaterialDomain.getId())).findFirst().orElse(null);
                if (!Objects.equals(newMaterialDomain, oldMaterialDomain)) {
                    needUpdateMaterials.add(newMaterialDomain);
                }
            } else {
                needUpdateMaterials.add(newMaterialDomain);
            }
        }
        insertOrUpdateMaterial(needUpdateMaterials.toArray(new ActivityMaterialDomain[needUpdateMaterials.size()]));
    }

    public List<ActivityMaterialDomain> findMaterials(String resourceCode, String activityCode, int activityVersion) {
        Example example = new Example(ActivityMaterialDomain.class);
        example.createCriteria().andEqualTo("resourceCode", resourceCode).andEqualTo("activityCode", activityCode).andEqualTo("activityVersion", activityVersion);
        return mybatisManager.selectActivityMaterialByExample(example);
    }

    public List<ActivityMaterialDomain> buildMaterials(JSONArray activityMaterials, PromoteActivityHistoryDomain activityHistory, String staticContentType) {
        if (activityMaterials == null) {
            return null;
        }
        Date now = new Date();
        List<ActivityMaterialDomain> list = Lists.newArrayListWithCapacity(activityMaterials.size());
        for (int i = 0; i < activityMaterials.size(); i++) {
            try {
                JSONObject jsonObject = activityMaterials.getJSONObject(i);
                ActivityMaterialDomain activityMaterialDomain = new ActivityMaterialDomain();
                activityMaterialDomain.setId(Optional.ofNullable(jsonObject.get("id")).map(x -> Long.parseLong(x.toString())).orElse(null));
                activityMaterialDomain.setName(jsonObject.getString("name"));
                String s = Optional.ofNullable(jsonObject.getJSONObject("content")).map(x -> x.toString()).orElse(null);
                activityMaterialDomain.setContent(s);
                activityMaterialDomain.setResourceCode(activityHistory.getResourceCode());
                activityMaterialDomain.setActivityCode(activityHistory.getCode());
                activityMaterialDomain.setActivityVersion(activityHistory.getVersion());
                activityMaterialDomain.setStaticContentType(staticContentType);
                if (activityMaterialDomain.getId() == null) {
                    activityMaterialDomain.setCreateTime(now);
                }
                activityMaterialDomain.setUpdateTime(now);
                list.add(activityMaterialDomain);
            } catch (Exception e) {
                log.error("get json error:", e);
                QMonitor.recordOne("buildMaterials_json_to_domain_error");
            }
        }
        return list;
    }

    public void insertOrUpdateMaterial(ActivityMaterialDomain... activityMaterialDomains) {
        if (activityMaterialDomains != null) {
            for (ActivityMaterialDomain activityMaterialDomain : activityMaterialDomains) {
                if (activityMaterialDomain.getId() != null) {
                    mybatisManager.updateByPrimaryKeySelective(activityMaterialDomain);
                } else {
                    mybatisManager.insert(activityMaterialDomain);
                }
            }
        }

    }

    @Transactional(rollbackFor = Exception.class)
    public boolean submitActivity(ActivityUpdateDto activityUpdateDto, MoFangUser moFangUser) throws ServiceException {
        PromoteActivityHistoryDomain domain = checkAndSaveDraft(activityUpdateDto, moFangUser);
        UpdateStatusDto updateStatusDto = new UpdateStatusDto();
        updateStatusDto.setCode(domain.getCode());
        updateStatusDto.setVersion(domain.getVersion());
        updateStatusDto.setUpdateReason("审核提交");
        updateStatusDto.setTargetActivityStatusEnum(APPROVING);

        //发起流程
        return updateStatusLock(updateStatusDto, moFangUser);

    }

    /**
     * 校验并预处理人群配置信息
     */
    private void validAndPreProcessCrowdConditionsInfo(CrowdCondition outerConditionGroup) throws ServiceException {
        List<CrowdCondition> groupConditions = outerConditionGroup.getCrowdConditions();
        for (CrowdCondition groupCondition : groupConditions) {
            List<CrowdCondition> crowdConditionInstances = groupCondition.getCrowdConditions();
            Map<String, List<CrowdCondition>> crowdConditionInstancesMapByCode = new LinkedHashMap<>();

            for (CrowdCondition conditionInstance : crowdConditionInstances) {
                List<CrowdCondition> conditions = crowdConditionInstancesMapByCode.get(conditionInstance.getCode());
                if (CollectionUtils.isEmpty(conditions)) {
                    conditions = new ArrayList<>();
                    crowdConditionInstancesMapByCode.put(conditionInstance.getCode(), conditions);
                }
                conditions.add(conditionInstance);
            }
            List<CrowdCondition> crowdConditions = mergeConditionForOneGroupCondition(crowdConditionInstancesMapByCode);
            groupCondition.setCrowdConditions(crowdConditions);
        }
    }

    private void processConditionForFrontEnd(CrowdCondition outerConditionGroup) throws ServiceException {
        List<CrowdCondition> groupConditions = outerConditionGroup.getCrowdConditions();
        for (CrowdCondition groupCondition : groupConditions) {
            List<CrowdCondition> crowdConditionInstances = groupCondition.getCrowdConditions();
            Map<String, List<CrowdCondition>> crowdConditionInstancesMapByCode = new LinkedHashMap<>();

            for (CrowdCondition conditionInstance : crowdConditionInstances) {
                List<CrowdCondition> conditions = crowdConditionInstancesMapByCode.get(conditionInstance.getCode());
                if (CollectionUtils.isEmpty(conditions)) {
                    conditions = new ArrayList<>();
                    crowdConditionInstancesMapByCode.put(conditionInstance.getCode(), conditions);
                }
                conditions.add(conditionInstance);
            }
            List<CrowdCondition> crowdConditions = mergeConditionForOneGroupConditionForFront(crowdConditionInstancesMapByCode);
            groupCondition.setCrowdConditions(crowdConditions);
        }
    }

    private List<CrowdCondition> mergeConditionForOneGroupConditionForFront(Map<String, List<CrowdCondition>> crowdConditionInstancesMapByCode) throws ServiceException {
        List<CrowdCondition> result = new ArrayList<>();
        for (Map.Entry<String, List<CrowdCondition>> codeGroupCondition : crowdConditionInstancesMapByCode.entrySet()) {
            AbstractPositionStrategy abstractPositionStrategy = (AbstractPositionStrategy) StrategyContainer.getStrategy(codeGroupCondition.getKey());
            if (abstractPositionStrategy == null) {
                throw new ServiceException(ErrorEnum.ACTIVITY_SUBMIT_ERROR.getCode(), ErrorEnum.ACTIVITY_SUBMIT_ERROR.getMessage() + "策略code" + codeGroupCondition.getKey() + "不存在");
            }
            result.addAll(abstractPositionStrategy.processCrowdConditionForFrontShow(codeGroupCondition.getValue()));
        }
        return result;
    }

    private List<CrowdCondition> mergeConditionForOneGroupCondition(Map<String, List<CrowdCondition>> crowdConditionInstancesMapByCode) throws ServiceException {
        List<CrowdCondition> result = new ArrayList<>();
        for (Map.Entry<String, List<CrowdCondition>> codeGroupCondition : crowdConditionInstancesMapByCode.entrySet()) {
            AbstractPositionStrategy abstractPositionStrategy = (AbstractPositionStrategy) StrategyContainer.getStrategy(codeGroupCondition.getKey());
            if (abstractPositionStrategy == null) {
                throw new ServiceException(ErrorEnum.ACTIVITY_SUBMIT_ERROR.getCode(), ErrorEnum.ACTIVITY_SUBMIT_ERROR.getMessage() + "策略code" + codeGroupCondition.getKey() + "不存在");

            }
            String errorMsg = abstractPositionStrategy.checkMngParam(codeGroupCondition.getValue());
            if (StringUtils.isNotBlank(errorMsg)) {
                //抛异常
                throw new ServiceException(ErrorEnum.ACTIVITY_SUBMIT_ERROR.getCode(), ErrorEnum.ACTIVITY_SUBMIT_ERROR.getMessage() + errorMsg);
            }

            result.addAll(abstractPositionStrategy.processCrowdConditionForMng(codeGroupCondition.getValue()));
        }
        return result;
    }


    public PromoteActivityHistoryDomain selectOnePromoteActivityHistoryActivity(PromoteActivityHistoryDomain promoteActivityHistoryDomain) {
        List<PromoteActivityHistoryDomain> select = mybatisManager.selectActivityHistory(promoteActivityHistoryDomain);
        if (CollectionUtils.isEmpty(select)) {
            return null;
        }
        return select.get(0);
    }


    @Transactional(rollbackFor = Exception.class)
    public boolean update(PromoteActivityHistoryDomain grayPromoteActivity, PromoteActivityHistoryDomain onlinePromoteActivity) {
        int gray = mybatisManager.updateByPrimaryKeySelective(grayPromoteActivity);
        int online = mybatisManager.updateByPrimaryKeySelective(onlinePromoteActivity);
        return gray > 0 && online > 0;
    }

    /**
     * 通过资源位code获取已上线活动
     *
     * @param code 资源位code
     * @return 已上线活动信息列表
     */
    public List<PromoteActivityHistoryDomain> getOnlineActivityByCode(String code) {
        try {
            Example example = new Example(PromoteActivityHistoryDomain.class);
            example.createCriteria().andEqualTo("resourceCode", code).andEqualTo("status", ActivityStatusEnum.ONLINE.getCode());
            return mybatisManager.selectActivityHistoryByExample(example);
        } catch (Exception e) {
            log.error("get_online_activity_by_code_error, code:{}", code, e);
            QMonitor.recordOne("get_online_activity_by_code_error");
        }
        return null;
    }

    public PromoteActivityHistoryDomain getOneByActivityCodeAndVersion(String activityCode, Integer activityVersion) {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("code", activityCode).andEqualTo("version", activityVersion);
        return mybatisManager.selectOneActivityHistoryByExample(example);
    }

    /**
     * 更新缓存
     * 目前可以投放的活动的列表的缓存
     * key : 资源位code
     * value: 资源位下面所有的 activityCode_version,activityCode_version
     */
    public void updateResourceRedis(String resourceCode, String activityCode) {
        try {
            // 缓存 资源位活动信息
            Example example = new Example(PromoteActivityHistoryDomain.class);
            Example.Criteria criteria = example.createCriteria();
            criteria.andEqualTo("resourceCode", resourceCode);
            criteria.andIn("status", Lists.newArrayList(ActivityStatusEnum.ONLINE.getCode(), ActivityStatusEnum.GRAY.getCode()));
            List<PromoteActivityHistoryDomain> promoteActivityHistoryDomains = mybatisManager.selectActivityHistoryByExample(example);
            if (CollectionUtils.isEmpty(promoteActivityHistoryDomains)) {
                QMonitor.recordOne("update_resource_redis_get_activity_null");
                log.error("更新缓存时，查询在线和灰度的活动为空，resourceCode：{}，activityCode：{}", resourceCode, activityCode);
                sendUpdateResourceRedisErrorMessage(resourceCode, activityCode);
            }
            StringBuilder value = new StringBuilder();
            for (PromoteActivityHistoryDomain promoteActivityHistoryDomain : promoteActivityHistoryDomains) {
                value.append(promoteActivityHistoryDomain.getCode()).append("_").append(promoteActivityHistoryDomain.getVersion()).append(",");
            }
            systemCacheManager.set(resourceCode, value.toString());
            // todo 缓存活动和策略信息
        } catch (Exception e) {
            QMonitor.recordOne("update_resource_redis_error");
            log.error("update_resource_redis_error，resourceCode：{}，activityCode：{}", resourceCode, activityCode);
        }
        sendUpdateResourceRedisErrorMessage(resourceCode, activityCode);
    }

    void sendUpdateResourceRedisErrorMessage(String resourceCode, String activityCode) {
        try {
            Message pm = producer.generateMessage(subject);
            pm.setProperty("resourceCode", resourceCode);
            pm.setProperty("activityCode", activityCode);
            log.info("update_resource_redis_retry_msg_error，resourceCode：{}，activityCode：{}", resourceCode, activityCode);
            producer.sendMessage(pm);
        } catch (Exception e) {
            log.error("update_resource_redis_retry_error,resourceCode：{}，activityCode：{}", resourceCode, activityCode);
            QMonitor.recordOne("update_resource_redis_retry_msg_error");
        }
    }


    public Integer createVersion(ActivityCreateDto activityCreateDto, MoFangUser moFangUser) throws ServiceException {
        // TODO 多查了一遍
        ResourcePositionDomain positionDomain = mybatisManager.selectResourcePositionByCode(activityCreateDto.getResourceCode());
        if (positionDomain == null) {
            throw new ServiceException(ErrorEnum.RESOURCE_CODE_NOT_EXITS.getCode(), ErrorEnum.RESOURCE_CODE_NOT_EXITS.getMessage());
        }
        Integer maxVersionNow = mybatisManager.maxVersion(activityCreateDto.getCode());

        Integer nowVersion = maxVersionNow + 1;
        //创建插入数据库
        Date now = new Date();
        PromoteActivityHistoryDomain domain = new PromoteActivityHistoryDomain();
        domain.setCode(activityCreateDto.getCode());
        domain.setVersion(nowVersion);
        domain.setName(activityCreateDto.getName());
        domain.setPreVersion(activityCreateDto.getPreVersion());
        domain.setResourceCode(activityCreateDto.getResourceCode());
        domain.setCreateTime(now);
        domain.setUpdateTime(now);
        domain.setCreator(moFangUser.getUserId());
        domain.setLastModifier(moFangUser.getUserId());
        domain.setStatus(ActivityStatusEnum.DRAFT.getCode());
        domain.setResponsiblePerson(JsonUtils.toJson(activityCreateDto.getResponsiblePerson()));
        domain.setWhiteListConfig("");
        mybatisManager.insertSelective(domain);
        return nowVersion;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean updateActivityBaseInfo(ActivityCreateDto activityCreateDto, MoFangUser moFangUser) throws ServiceException {
        //活动不为空校验
        Example activityExample = new Example(PromoteActivityDomain.class);
        activityExample.createCriteria().andEqualTo("code", activityCreateDto.getCode());
        PromoteActivityDomain promoteActivityDomain = mybatisManager.selectOneActivityByExample(activityExample);
        //更新前校验
        checkBeforeUpdate(activityCreateDto, promoteActivityDomain, moFangUser);

        promoteActivityDomain.setName(activityCreateDto.getName());
        promoteActivityDomain.setLastModifier(moFangUser.getUserId());
        promoteActivityDomain.setDefaultFlag(activityCreateDto.getDefaultFlag());
        promoteActivityDomain.setResponsiblePerson(StringUtils.join(activityCreateDto.getResponsiblePerson(), ","));
        // 更新基本活动信息
        int updatePromoteActivity = mybatisManager.updateByPrimaryKeySelective(promoteActivityDomain);
        //更新资源位最后修改人
        resourcePositionService.updateResourceUpdater(activityCreateDto.getCode(), moFangUser);
        // 更新在线时间
        mybatisManager.updateActivityPeriod(activityCreateDto.getCode(), activityCreateDto.getStartTime(), activityCreateDto.getEndTime());
        //更新版本信息
        updateActivityHistory(activityCreateDto);
        return updatePromoteActivity > 0;
    }


    /**
     * 新增活动
     *
     * @param activityCreateDto 活动参数信息
     * @param moFangUser        当前用户
     * @return
     * @throws ServiceException 异常
     */
    public ActivityDetailVo create(ActivityCreateDto activityCreateDto, MoFangUser moFangUser) throws ServiceException {
        //首先根据资源位resourceCode 查出来下属所有的活动activityCode
        PromoteActivityDomain param = new PromoteActivityDomain();
        param.setResourceCode(activityCreateDto.getResourceCode());
        List<PromoteActivityDomain> promoteActivityDomains = selectActivityList(param);
        //插入前校验
        checkBeforeCreate(activityCreateDto, moFangUser, promoteActivityDomains);
        int priority;
        //兜底活动优先级最低
        if (activityCreateDto.getDefaultFlag() == CommonConstant.NUM_ONE) {
            priority = DEFAULT_ACTIVITY_PRIORITY;
        } else {
            promoteActivityDomains = promoteActivityDomains.stream().filter(s -> s.getDefaultFlag() != CommonConstant.NUM_ONE).collect(Collectors.toList());
            priority = CollectionUtils.isEmpty(promoteActivityDomains) ? 1 : promoteActivityDomains.get(promoteActivityDomains.size() - 1).getPriority() + 1;
        }

        //创建插入数据库
        PromoteActivityHistoryDomain domain = new PromoteActivityHistoryDomain();
        //自动生成活动code 生成规则,判断资源位code 有没有下划线，有的话改成驼峰然后拼接Activity+优先级
        String prefix = activityCreateDto.getResourceCode().contains("_") ? CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, activityCreateDto.getResourceCode()) : activityCreateDto.getResourceCode();
        domain.setCode(prefix + "Activity" + priority);
        domain.setName(activityCreateDto.getName());
        domain.setResourceCode(activityCreateDto.getResourceCode());
        domain.setWhiteList("");
        domain.setWhiteListConfig("");
        domain.setVersion(1);
        domain.setPriority(priority);
        domain.setResponsiblePerson(StringUtils.join(activityCreateDto.getResponsiblePerson(), ","));
        domain.setStartTime(activityCreateDto.getStartTime());
        domain.setEndTime(activityCreateDto.getEndTime());
        domain.setCreateTime(new Date());
        domain.setUpdateTime(new Date());
        domain.setStatus(ActivityStatusEnum.DRAFT.getCode());
        domain.setCreator(moFangUser.getUserId());
        domain.setLastModifier(moFangUser.getUserId());
        domain.setAutomatic(activityCreateDto.getAutomatic());
        domain.setStartTime(activityCreateDto.getStartTime());
        domain.setEndTime(activityCreateDto.getEndTime());
        //插入活动历史信息
        boolean saveHistorySuccess = mybatisManager.insertSelective(domain) > 0;
        if (!saveHistorySuccess) {
            log.error("保存资源位活动版本失败，activityCreateDto={}", JsonUtils.toJson(activityCreateDto));
            QMonitor.recordOne("save_activity_history_failed");
            throw new ServiceException(SYSTEM_ERROR.getCode(), ErrorEnum.SYSTEM_ERROR.getMessage());
        }

        //创建活动
        PromoteActivityDomain promoteActivityDomain = new PromoteActivityDomain();
        promoteActivityDomain.setCreator(moFangUser.getUserId());
        promoteActivityDomain.setResourceCode(domain.getResourceCode());
        promoteActivityDomain.setName(domain.getName());
        promoteActivityDomain.setCode(domain.getCode());
        promoteActivityDomain.setUpdateTime(new Date());
        promoteActivityDomain.setCreateTime(new Date());
        promoteActivityDomain.setResponsiblePerson(StringUtils.join(activityCreateDto.getResponsiblePerson(), ","));
        promoteActivityDomain.setLastModifier(moFangUser.getUserId());
        promoteActivityDomain.setPriority(priority);
        promoteActivityDomain.setDefaultFlag(activityCreateDto.getDefaultFlag());
        //插入活动信息
        boolean saveActivitySuccess = mybatisManager.insertSelective(promoteActivityDomain) > 0;
        if (!saveActivitySuccess) {
            log.error("保存资源位活动失败，activityCreateDto={}", JsonUtils.toJson(activityCreateDto));
            QMonitor.recordOne("save_activity_failed");
            throw new ServiceException(SYSTEM_ERROR.getCode(), ErrorEnum.SYSTEM_ERROR.getMessage());
        }
        //更新资源位最后修改人
        resourcePositionService.updateResourceUpdater(activityCreateDto.getCode(), moFangUser);

        ActivityDetailVo result = new ActivityDetailVo();
        result.setVersion(domain.getVersion());
        result.setResourceCode(domain.getResourceCode());
        result.setResponsiblePerson(CommonConstant.SPLITTER_COMMA.splitToList(domain.getResponsiblePerson()));
        result.setCode(domain.getCode());
        result.setStatus(domain.getStatus());
        result.setName(domain.getName());
        result.setId(domain.getId());
        result.setPriority(domain.getPriority());
        result.setCreator(domain.getCreator());
        result.setLastModifier(domain.getLastModifier());
        result.setUpdateTime(domain.getUpdateTime());
        result.setCreateTime(domain.getCreateTime());
        result.setAllowNew(true);
        return result;
    }

    /**
     * 保存前置校验
     *
     * @param activityCreateDto      活动参数信息
     * @param moFangUser             当前用户信息
     * @param promoteActivityDomains 资源位活动信息
     */
    private void checkBeforeCreate(ActivityCreateDto activityCreateDto, MoFangUser moFangUser, List<PromoteActivityDomain> promoteActivityDomains) throws ServiceException {
        //资源位有效性校验
        ResourcePositionDomain positionDomain = mybatisManager.selectResourcePositionByCode(activityCreateDto.getResourceCode());
        if (positionDomain == null) {
            throw new ServiceException(ErrorEnum.RESOURCE_CODE_NOT_EXITS.getCode(), ErrorEnum.RESOURCE_CODE_NOT_EXITS.getMessage());
        }

        //活动code唯一性校验
        Long count = mybatisManager.countOfCode(activityCreateDto.getCode());
        if (count != null && count > 0) {
            throw new ServiceException(ErrorEnum.ACTIVITY_CODE_EXISTS.getCode(), ErrorEnum.ACTIVITY_CODE_EXISTS.getMessage());
        }

        //活动负责人校验
        if (activityCreateDto.getResponsiblePerson() == null || activityCreateDto.getResponsiblePerson().size() < CommonConstant.NUM_TWO) {
            throw new ServiceException(ErrorEnum.AT_LEAST_TWO_USER.getCode(), ErrorEnum.AT_LEAST_TWO_USER.getMessage());
        }

        PromoteActivityDomain defaultActivity = null;
        //活动优先级校验
        if (CollectionUtils.isNotEmpty(promoteActivityDomains)) {
            defaultActivity = promoteActivityDomains.stream().filter(s -> CommonConstant.NUM_ONE == s.getDefaultFlag()).findFirst().orElse(null);
            promoteActivityDomains.sort(Comparator.comparing(PromoteActivityDomain::getPriority));
            boolean contains = promoteActivityDomains.stream().map(PromoteActivityDomain::getPriority).collect(Collectors.toSet()).contains(activityCreateDto.getPriority());
            if (contains) {
                throw new ServiceException(ErrorEnum.REPEAT_PRIORITY.getCode(), ErrorEnum.REPEAT_PRIORITY.getMessage());
            }
        }
        //创建为非兜底活动
        if (activityCreateDto.getDefaultFlag() == CommonConstant.NUM_ZERO) {
            return;
        }
        //兜底活动不为空
        if (defaultActivity != null) {
            throw new ServiceException(ErrorEnum.DEFAULT_ACTIVITY_IS_EXIST.getCode(), ErrorEnum.DEFAULT_ACTIVITY_IS_EXIST.getMessage());
        }

        //只有资源位负责人或超管才能创建兜底活动
        if (!positionDomain.getResponsiblePerson().contains(moFangUser.getUserId()) && !resourceManagerCommonService.defaultResponsible().contains(moFangUser.getUserId())) {
            throw new ServiceException(ErrorEnum.NO_AUTHORITY_CREATE_DEFAULT_ACTIVITY.getCode(), ErrorEnum.NO_AUTHORITY_CREATE_DEFAULT_ACTIVITY.getMessage());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Integer saveDraft(ActivityUpdateDto activityUpdateDto, MoFangUser moFangUser) throws ServiceException {
        String lockKey = "ACTIVITY_UPDATE_" + activityUpdateDto.getCode();
        return new RedisLockTemplate<ActivityUpdateDto, Integer>() {

            @SneakyThrows
            @Override
            public Integer process(ActivityUpdateDto activityStatusChangeDto) {
                PromoteActivityHistoryDomain domain = checkAndSaveDraft(activityUpdateDto, moFangUser);
                return domain.getVersion();
            }

            @SneakyThrows
            @Override
            public Integer notGetLockProcess(ActivityUpdateDto updateStatusParam) {
                QMonitor.recordOne("activity_update_status_repeat_operation");
                throw new ServiceException(ErrorEnum.REPEAT_OPERATION.getCode(), ErrorEnum.REPEAT_OPERATION.getMessage());
            }
        }.redisLockReturn(redisManager.getSedis3(), lockKey, lockActivityUpdateStatusTimeOut, activityUpdateDto);
    }

    private Integer preCreateVersion(ActivityUpdateDto activityUpdateDto, MoFangUser moFangUser) throws ServiceException {
        //提前创建一个活动版本
        ActivityCreateDto createDto = new ActivityCreateDto();
        createDto.setCode(activityUpdateDto.getCode());
        createDto.setResourceCode(activityUpdateDto.getResourceCode());
        createDto.setPreVersion(activityUpdateDto.getPreVersion());
        return createVersion(createDto, moFangUser);

    }

    /**
     * 更新资源位可用活动列表以及活动缓存信息;
     */
    public void updateActivityAllCache(String activityCode, Integer version) {

        PromoteActivityHistoryDomain activityHistoryDomain = selectByCode(activityCode, version);
        List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains = selectStrategyHistoryListByCodeVersion(activityHistoryDomain.getCode(), activityHistoryDomain.getVersion());

        //更新缓存信息
        ActivityHistoryCacheInfo activityHistoryCacheInfo = new ActivityHistoryCacheInfo();
        activityHistoryCacheInfo.setActivityHistoryDomain(activityHistoryDomain);
        activityHistoryCacheInfo.setStrategyHistoryDomains(strategyHistoryDomains);
        //更新到缓存,包含自身的状态
        systemCacheManager.set(getActivityCacheKey(activityCode, version), JsonUtils.toJson(activityHistoryCacheInfo));

        //更新资源位下的活动列表以及更新活动信息;
        updateCacheAvailableActivities(activityHistoryDomain.getResourceCode(), activityCode, version, ActivityStatusEnum.getEnumByCode(activityHistoryDomain.getStatus()));

    }


    public void updateCacheAvailableActivities(String posCode, String activityCode, Integer version, ActivityStatusEnum activityStatus) {
        String posKey = getActivityListStrKey(posCode);
        String config = redisManager.get(posKey);
        Set<String> activityCodes = null;
        if (StringUtils.isBlank(config)) {
            activityCodes = Sets.newHashSet();
        } else {
            activityCodes = Sets.newHashSet(Lists.newArrayList(config.split(",")));
        }

        //资源位配置
        if (ActivityStatusEnum.GRAY == activityStatus || ActivityStatusEnum.ONLINE == activityStatus) {
            activityCodes.add(getActivityCacheKey(activityCode, version));
        } else {
            activityCodes.remove(getActivityCacheKey(activityCode, version));
        }
        systemCacheManager.set(posKey, StringUtils.join(activityCodes, ","));
    }


    public ActivityDetailVoPageVo versionQuery(ActivityVersionQueryParamDto activityVersionQueryParamDto) throws IOException, ServiceException {
        Integer pageSize = activityVersionQueryParamDto.getPageSize();
        Integer pageNum = activityVersionQueryParamDto.getPageNum();
        PageHelper.startPage(pageNum, pageSize);
        List<PromoteActivityHistoryDomain> lists = versionSelectList(activityVersionQueryParamDto);
        PageInfo<PromoteActivityHistoryDomain> pageInfo = new PageInfo<>(lists);
        Long totalNum = pageInfo.getTotal();
        PromoteActivityDomain promoteActivityDomain = selectOnePromoteActivityByCode(activityVersionQueryParamDto.getActivityCode());
        List<ActivityDetailVo> activityDetailVos = buildStrategyHistoryDomainsToDetailVos(lists, promoteActivityDomain);
        return new ActivityDetailVoPageVo(Long.parseLong(String.valueOf(totalNum)), activityDetailVos);
    }

    public PromoteActivityDomain selectOnePromoteActivityByCode(String activityCode) {
        Example example = new Example(PromoteActivityDomain.class);
        example.createCriteria().andEqualTo("code", activityCode);
        return mybatisManager.selectOneActivityByExample(example);
    }

    public int versionSelectListCount(ActivityVersionQueryParamDto activityVersionQueryParamDto) {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        Example.Criteria criteria = example.createCriteria().andEqualTo("code", activityVersionQueryParamDto.getActivityCode());
        if (activityVersionQueryParamDto.getVersion() != null) {
            criteria.andEqualTo("version", activityVersionQueryParamDto.getVersion());
        }
        return mybatisManager.selectActivityHistoryCountByExample(example);
    }

    public List<PromoteActivityHistoryDomain> versionSelectList(ActivityVersionQueryParamDto activityVersionQueryParamDto) {
        Integer version = activityVersionQueryParamDto.getVersion();
        String activityCode = activityVersionQueryParamDto.getActivityCode();
        if (version != null) {
            Example example = new Example(PromoteActivityHistoryDomain.class);
            example.createCriteria().andEqualTo("code", activityCode)
                    .andEqualTo("version", version);
            return mybatisManager.selectActivityHistoryByExample(example);
        }
        Integer pageNum = activityVersionQueryParamDto.getPageNum();
        Integer pageSize = activityVersionQueryParamDto.getPageSize();
        PageHelper.startPage(pageNum, pageSize);
        return mybatisManager.queryOrder(activityCode);
    }

    private List<ActivityDetailVo> buildStrategyHistoryDomainsToDetailVos(List<PromoteActivityHistoryDomain> lists, PromoteActivityDomain promoteActivityDomain) throws IOException, ServiceException {
        if (CollectionUtils.isEmpty(lists)) {
            return Collections.emptyList();
        }
        Set<String> defaultedResponsible = resourceManagerCommonService.defaultResponsible();
        List<ActivityDetailVo> result = new ArrayList<>(lists.size());
        ResourcePositionDomain positionInfo = mybatisManager.selectResourcePositionByCode(promoteActivityDomain.getResourceCode());

        for (PromoteActivityHistoryDomain domain : lists) {
            List<String> responsibleList = CommonConstant.COMMA_SPLITTER.splitToList(promoteActivityDomain.getResponsiblePerson());
            ActivityDetailVo item = new ActivityDetailVo();
            item.setId(domain.getId());
            item.setCreator(domain.getCreator());
            item.setCode(domain.getCode());
            item.setResourceName(positionInfo.getName());
            item.setName(promoteActivityDomain.getName());
            item.setUpdateTime(domain.getUpdateTime());
            item.setCreateTime(domain.getCreateTime());
            item.setLastModifier(domain.getLastModifier());
            item.setStartTime(domain.getStartTime());
            item.setEndTime(domain.getEndTime());
            item.setVersion(domain.getVersion());
            item.setPreVersion(domain.getPreVersion());
            item.setProcessId(domain.getProcessId());
            item.setPriority(domain.getPriority());
            item.setStatus(domain.getStatus());
            item.setGrayRate(domain.getGrayRate());
            item.setResponsiblePerson(responsibleList);
            defaultedResponsible.addAll(responsibleList);
            item.setAdministrators(defaultedResponsible);
            item.setResourceCode(domain.getResourceCode());
            item.setAllowNew(true);
            if (domain.getEndTime() != null) {
                item.setExpireTime(domain.getEndTime().getTime());
            }

            if (StringUtils.isNotBlank(domain.getWhiteList())) {
                item.setWhiteList(Lists.newArrayList(domain.getWhiteList().split(",")));
            }

            if (StringUtils.isNotBlank(domain.getWhiteListConfig())) {
                item.setMockConditionConfig(JsonUtils.fromJson(domain.getWhiteListConfig(), List.class));
            }


            List<ActivityMaterialDomain> materials = findMaterials(domain.getResourceCode(), domain.getCode(), domain.getVersion());
            List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains = selectStrategyHistoryListByCodeVersion(domain.getCode(), domain.getVersion());
            if (CollectionUtils.isNotEmpty(strategyHistoryDomains)) {
                List<ActivityStrategyUpdateDto> strategies = new ArrayList<>(strategyHistoryDomains.size());
                for (PromoteActivityStrategyHistoryDomain dbStrategyDomain : strategyHistoryDomains) {
                    ActivityStrategyUpdateDto strategyUpdateDto = new ActivityStrategyUpdateDto();
                    strategyUpdateDto.setId(dbStrategyDomain.getId());
                    strategyUpdateDto.setPriority(dbStrategyDomain.getPriority());
                    strategyUpdateDto.setRotationInterval(dbStrategyDomain.getRotationInterval());
                    strategyUpdateDto.setGroupBackUpImage(dbStrategyDomain.getGroupBackUpImage());
                    strategyUpdateDto.setJumpType(dbStrategyDomain.getJumpType());
                    strategyUpdateDto.setJumpUrl(dbStrategyDomain.getJumpUrl());
                    strategyUpdateDto.setDisplayType(dbStrategyDomain.getDisplayType());
                    List<String> materialNames = extractMaterials(domain, dbStrategyDomain.getContentConfig(), dbStrategyDomain.getStaticType(), materials);
                    strategyUpdateDto.setStaticContent(materialNames);
                    CrowdCondition crowdCondition = JsonUtils.fromJson(dbStrategyDomain.getCrowdConfig(), CrowdCondition.class);

                    // 老策略配置，需要先转换
                    if (Objects.nonNull(crowdCondition)) {
                        processConditionForFrontEnd(crowdCondition);
                    }
                    strategyUpdateDto.setCrowdCondition(crowdCondition);

                    // 新规则行为，可直接透传
                    strategyUpdateDto.setRuleExpression(JsonUtils.fromJson(dbStrategyDomain.getRuleConfig(), RuleExpression.class));
                    JavaType javaType = JsonUtils.buildCollectionType(List.class, ActionExpression.class);
                    strategyUpdateDto.setActionExpression(JsonUtils.fromJson(dbStrategyDomain.getActionConfig(), javaType));

                    strategyUpdateDto.setStaticContentType(dbStrategyDomain.getStaticType());
                    strategies.add(strategyUpdateDto);
                }
                item.setStrategyUpdateDtos(strategies);
            }
            item.setActivityMaterials(transformMaterialsJSONArray(materials));
            //理论上某个活动的某个版本的展现形式是一样的
            if (CollectionUtils.isNotEmpty(strategyHistoryDomains) && strategyHistoryDomains.get(0) != null) {
                item.setDisplayType(strategyHistoryDomains.get(0).getDisplayType());
                item.setStaticContentType(strategyHistoryDomains.get(0).getStaticType());
            }
            result.add(item);
        }

        // 允许前3个活动版本"回滚"、"升级"（前提是资源位code已加白）
        allowUpgradeRollback(result);

        return result;
    }


    /**
     * 允许前3个活动版本"回滚"、"升级"
     *
     * @param activityVersions 已排序好的活动版本信息（从高到低）
     */
    private void allowUpgradeRollback(List<ActivityDetailVo> activityVersions) {
        for (int i = 0; i < allowUrThreshold; i++) {
            if (i + 1 <= activityVersions.size()) {
                activityVersions.get(i).setAllowUr(true);
            }
        }
    }


    private List<String> extractMaterials(PromoteActivityHistoryDomain domain, String contentConfig, String staticContentType, List<ActivityMaterialDomain> materials) throws IOException {
        JSONArray jr = JsonUtils.toBean(contentConfig, JSONArray.class);
        List<String> materialNames = Lists.newArrayList();
        /**
         * 如果是老数据，那么需要提取contentConfig里面的数据。并且生成素材名称。
         * 判断素材是否是一样的，就是看 content，resourceCode，activityCode， activityVersion， staticContentType 这几个是否一样。
         * 如果原本的素材池里面没有这个数据，那么提取出来加入素材池，并且把名字加入结果集。
         * 如果有这条数据，那么直接把对应的记录名字找出来，加入返回值结果集。
         */
        for (int i = 0; i < jr.size(); i++) {
            JSONObject jsonObject = jr.getJSONObject(i);
            ActivityMaterialDomain materialDomain = new ActivityMaterialDomain();
            materialDomain.setContent(jsonObject.toString());
            materialDomain.setResourceCode(domain.getResourceCode());
            materialDomain.setActivityCode(domain.getCode());
            materialDomain.setActivityVersion(domain.getVersion());
            materialDomain.setStaticContentType(staticContentType);
            String materialName;
            if (!materials.contains(materialDomain)) {
                materialName = StringUtils.defaultString(jsonObject.getString(MATERIAL_NAME), UUID.randomUUID().toString());
                materialDomain.setName(materialName);
                materials.add(materialDomain);
            } else {
                materialName = materials.stream().filter(x -> x.equals(materialDomain)).findFirst().map(ActivityMaterialDomain::getName).get();
            }
            materialNames.add(materialName);
        }

        return materialNames;
    }

    private JSONArray transformMaterialsJSONArray(List<ActivityMaterialDomain> materials) {
        if (CollectionUtils.isEmpty(materials)) {
            return new JSONArray();
        }
        JSONArray jr = new JSONArray();
        for (ActivityMaterialDomain material : materials) {
            JSONObject jsonObject = new JSONObject();
            if (material.getId() != null) {
                jsonObject.put("id", material.getId());
            }
            jsonObject.put("name", material.getName());
            jsonObject.put("content", JsonUtils.fromJson(material.getContent(), JSONObject.class));
            jr.add(jsonObject);
        }
        return jr;
    }


    @Transactional(rollbackFor = Exception.class)
    public Boolean updateWhiteListConfigWrapper(ActivityWhiteListConfigDto activityStatusChangeDto, MoFangUser moFangUser) {
        String lockKey = "ACTIVITY_UPDATE_STATUS_" + activityStatusChangeDto.getActivityCode();
        return new RedisLockTemplate<ActivityWhiteListConfigDto, Boolean>() {

            @SneakyThrows
            @Override
            public Boolean process(ActivityWhiteListConfigDto activityStatusChangeDto) {
                return updateWhiteListConfig(activityStatusChangeDto, moFangUser);
            }

            @SneakyThrows
            @Override
            public Boolean notGetLockProcess(ActivityWhiteListConfigDto updateStatusParam) {
                QMonitor.recordOne("activity_update_status_repeat_operation");
                throw new ServiceException(ErrorEnum.REPEAT_OPERATION.getCode(), ErrorEnum.REPEAT_OPERATION.getMessage());
            }
        }.redisLockReturn(redisManager.getSedis3(), lockKey, lockActivityUpdateStatusTimeOut, activityStatusChangeDto);
    }

    /**
     * 更新白名单配置
     */
    public Boolean updateWhiteListConfig(ActivityWhiteListConfigDto configDto, MoFangUser moFangUser) {
        //查询历史记录信息
        PromoteActivityHistoryDomain historyDomain = selectByCode(configDto.getActivityCode(), configDto.getVersion());
        if (historyDomain == null) {
            log.info("活动信息不存在，活动编码:{} 版本:{}", configDto.getActivityCode(), configDto.getVersion());
            return false;
        }
        ActivityStatusEnum activityStatusEnum = ActivityStatusEnum.getEnumByCode(historyDomain.getStatus());
        if (!(activityStatusEnum == ActivityStatusEnum.GRAY || activityStatusEnum == ActivityStatusEnum.ONLINE)) {
            log.info("活动信息状态不合法，活动编码:{} 状态:{}", configDto.getActivityCode(), historyDomain.getStatus());
            return false;
        }
        PromoteActivityHistoryDomain pending = new PromoteActivityHistoryDomain();
        //更新数据库字段
        if (CollectionUtils.isNotEmpty(configDto.getWhiteList())) {
            pending.setWhiteList(StringUtils.join(configDto.getWhiteList(), ","));
        }
        //校验前端填写的mock数据是否OK
        checkMockConfig(configDto);
        pending.setWhiteListConfig(JsonUtils.toJson(configDto.getMockConditionConfig()));
        pending.setId(historyDomain.getId());
        pending.setUpdateTime(new Date());
        pending.setLastModifier(moFangUser.getUserId());
        int effCount = mybatisManager.updateByPrimaryKeySelective(pending);
        if (effCount <= 0) {
            return false;
        }
        //更新缓存 TODO 删除
        updateActivityAllCache(configDto.getActivityCode(), configDto.getVersion());
        return true;
    }

    private void checkMockConfig(ActivityWhiteListConfigDto configDto) {

    }


    @Transactional(rollbackFor = Exception.class)
    public Boolean updateActivityGrayWrapper(ActivityGrayUpdateDto activityStatusChangeDto, MoFangUser moFangUser) {
        String lockKey = "ACTIVITY_UPDATE_STATUS_" + activityStatusChangeDto.getActivityCode();
        return new RedisLockTemplate<ActivityGrayUpdateDto, Boolean>() {

            @SneakyThrows
            @Override
            public Boolean process(ActivityGrayUpdateDto activityStatusChangeDto) {
                return updateActivityGray(activityStatusChangeDto, moFangUser);
            }

            @SneakyThrows
            @Override
            public Boolean notGetLockProcess(ActivityGrayUpdateDto updateStatusParam) {
                QMonitor.recordOne("activity_update_status_repeat_operation");
                throw new ServiceException(ErrorEnum.REPEAT_OPERATION.getCode(), ErrorEnum.REPEAT_OPERATION.getMessage());
            }
        }.redisLockReturn(redisManager.getSedis3(), lockKey, lockActivityUpdateStatusTimeOut, activityStatusChangeDto);
    }

    /**
     * 更新活动灰度信息;只有灰度中的才会更新活动灰度，否则不变更灰度.
     */
    public Boolean updateActivityGray(ActivityGrayUpdateDto grayUpdateDto, MoFangUser moFangUser) {
        //查询活动信息
        PromoteActivityHistoryDomain historyDomain = selectByCode(grayUpdateDto.getActivityCode(), grayUpdateDto.getVersion());
        if (historyDomain == null) {
            log.info("活动信息不存在，活动编码:{} 版本:{}", grayUpdateDto.getActivityCode(), grayUpdateDto.getVersion());
            return false;
        }
        ActivityStatusEnum activityStatusEnum = ActivityStatusEnum.getEnumByCode(historyDomain.getStatus());

        if (!(activityStatusEnum == ActivityStatusEnum.GRAY || activityStatusEnum == ActivityStatusEnum.ONLINE)) {
            log.info("活动信息状态不合法，活动编码:{} 状态:{}", grayUpdateDto.getActivityCode(), historyDomain.getStatus());
            return false;
        }
        //更新数据库然后更新缓存

        PromoteActivityHistoryDomain pending = new PromoteActivityHistoryDomain();
        pending.setId(historyDomain.getId());
        pending.setGrayRate(grayUpdateDto.getRate());
        pending.setUpdateTime(new Date());
        pending.setLastModifier(moFangUser.getUserId());

        //更新历史版本信息
        int effCount = mybatisManager.updateByPrimaryKeySelective(pending);
        if (effCount <= 0) {
            return false;
        }
        //更新资源位最后修改人
        resourcePositionService.updateResourceUpdater(grayUpdateDto.getActivityCode(), moFangUser);

        //更新缓存
        updateActivityAllCache(historyDomain.getCode(), historyDomain.getVersion());
        return true;
    }


    private List<PromoteActivityDomain> selectActivityList(PromoteActivityDomain param) {
        Example example = new Example(PromoteActivityDomain.class);
        Example.Criteria criteria = example.createCriteria().andEqualTo("resourceCode", param.getResourceCode());
        if (StringUtils.isNotBlank(param.getName())) {
            criteria.andEqualTo("name", param.getName());
        }
        if (StringUtils.isNotBlank(param.getCode())) {
            criteria.andEqualTo("code", param.getCode());
        }
        example.orderBy("id").desc();
        return mybatisManager.selectActivityByExample(example);
    }


    private int selectActivityListCount(PromoteActivityDomain param) {
        Example example = new Example(PromoteActivityDomain.class);
        Example.Criteria criteria = example.createCriteria().andEqualTo("resourceCode", param.getResourceCode());
        if (StringUtils.isNotBlank(param.getName())) {
            criteria.andEqualTo("name", param.getName());
        }
        if (StringUtils.isNotBlank(param.getCode())) {
            criteria.andEqualTo("code", param.getCode());
        }
        return mybatisManager.selectActivityCountByExample(example);
    }

    /**
     * 查询活动信息
     */
    public ActivityDetailVoPageVo list(ActivityListQueryParamDto listQueryParamDto) {
        PageHelper.startPage(listQueryParamDto.getPageNum(), listQueryParamDto.getPageSize());
        PromoteActivityDomain param = new PromoteActivityDomain();
        param.setResourceCode(listQueryParamDto.getResourcePositionCode());
        param.setCode(listQueryParamDto.getCode());
        param.setName(listQueryParamDto.getName());

        List<PromoteActivityDomain> promoteActivityDomain = selectActivityList(param);
        List<ActivityDetailVo> result = transferToDetailVo(promoteActivityDomain);
        List<ActivityDetailVo> activityDetailVoList = Lists.newArrayList();
        if (CollectionUtils.isNotEmpty(result)) {
            //兜底活动
            ActivityDetailVo defaultActivity = result.stream().filter(s -> CommonConstant.NUM_ONE == s.getDefaultFlag()).findFirst().orElse(null);
            //兜底活动不为空的话放在第一位
            if (defaultActivity != null) {
                result.remove(defaultActivity);
                activityDetailVoList.add(defaultActivity);
            }
            List<ActivityDetailVo> offLineActivityList = result.stream().filter(s -> ActivityStatusEnum.OFFLINE.getCode().equals(s.getStatus())).collect(Collectors.toList());
            result.removeAll(offLineActivityList);
            offLineActivityList.sort(Comparator.comparing(ActivityDetailVo::getPriority));
            //按照优先级排序
            result.sort(Comparator.comparing(ActivityDetailVo::getPriority));
            activityDetailVoList.addAll(result);
            activityDetailVoList.addAll(offLineActivityList);
        }
        //查询活动信息;
        int totalNum = selectActivityListCount(param);
        return new ActivityDetailVoPageVo(Long.parseLong(String.valueOf(totalNum)), activityDetailVoList);
    }

    private List<ActivityDetailVo> transferToDetailVo(List<PromoteActivityDomain> promoteActivityDomains) {
        if (CollectionUtils.isEmpty(promoteActivityDomains)) {
            return Collections.emptyList();
        }

        Set<String> defaultedResponsible = resourceManagerCommonService.defaultResponsible();
        List<ActivityDetailVo> result = new ArrayList<>();
        for (PromoteActivityDomain activityDomain : promoteActivityDomains) {
            ActivityDetailVo detailVo = new ActivityDetailVo();
            detailVo.setId(activityDomain.getId());
            detailVo.setLastModifier(activityDomain.getLastModifier());
            detailVo.setName(activityDomain.getName());
            detailVo.setPriority(activityDomain.getPriority());
            detailVo.setCode(activityDomain.getCode());
            detailVo.setCreator(activityDomain.getCreator());
            detailVo.setCreateTime(activityDomain.getCreateTime());
            detailVo.setUpdateTime(activityDomain.getUpdateTime());
            detailVo.setResourceCode(activityDomain.getResourceCode());
            detailVo.setDefaultFlag(activityDomain.getDefaultFlag());
            List<String> responsibleList = CommonConstant.COMMA_SPLITTER.splitToList(activityDomain.getResponsiblePerson());
            detailVo.setResponsiblePerson(responsibleList);
            defaultedResponsible.addAll(responsibleList);
            detailVo.setAdministrators(defaultedResponsible);

            //最近一次版本历史
            PromoteActivityHistoryDomain maxVersionActivityHistory = promoteActivityHistoryActivityMapper.queryMaxVersionActivityHistory(activityDomain.getCode());
            if (maxVersionActivityHistory != null) {
                detailVo.setStartTime(maxVersionActivityHistory.getStartTime());
                detailVo.setEndTime(maxVersionActivityHistory.getEndTime());
            }
            // 设置活动状态
            PromoteActivityHistoryDomain promoteActivityHistoryDomain = queryOnLineActivity(activityDomain.getCode());
            detailVo.setStatus(promoteActivityHistoryDomain == null ? ActivityStatusEnum.OFFLINE.getCode() : promoteActivityHistoryDomain.getStatus());
            // 设置在线时间
            List<PromoteActivityHistoryDomain> activityList = mybatisManager.queryRecentActivity(activityDomain.getCode(), 1);
            if (CollectionUtils.isNotEmpty(activityList)) {
                detailVo.setStartTime(activityList.get(0).getStartTime());
                detailVo.setEndTime(activityList.get(0).getEndTime());
            }
            // 设置过期时间
            if (promoteActivityHistoryDomain != null && promoteActivityHistoryDomain.getEndTime() != null) {
                detailVo.setExpireTime(promoteActivityHistoryDomain.getEndTime().getTime());
            }
            result.add(detailVo);
        }
        return result;
    }

    /**
     * 查找该活动的在线版本
     *
     * @param activityCode 活动code
     * @return
     */
    private PromoteActivityHistoryDomain queryOnLineActivity(String activityCode) {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("code", activityCode)
                .andEqualTo("status", ActivityStatusEnum.ONLINE.getCode());
        return promoteActivityHistoryActivityMapper.selectOneByExample(example);
    }

    /**
     * 得到当前可用的历史活动信息
     */
    public List<PromoteActivityHistoryDomain> getAvailablePromoteActivityHistoryDomains() {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andIn("status", Lists.newArrayList(ActivityStatusEnum.ONLINE.getCode(), ActivityStatusEnum.GRAY.getCode()));
        return mybatisManager.selectActivityHistoryByExample(example);
    }


    public List<PromoteActivityHistoryDomain> getOnlineGrayActivityHistories(String resourceCode) {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("resourceCode", resourceCode).andIn("status", Lists.newArrayList(ActivityStatusEnum.ONLINE.getCode(), ActivityStatusEnum.GRAY.getCode()));
        example.orderBy("id").desc();
        return mybatisManager.selectActivityHistoryByExample(example);
    }

    /**
     * 从数据库查询当前可用的活动列表
     */
    private String[] getOnlineActivityVersionKeysFromDb(String posCode) {
        //查询所有活动的版本信息,并同步到缓存ResourcePositionDomain
        List<PromoteActivityHistoryDomain> targetDomains = getOnlineGrayActivityHistories(posCode);
        if (CollectionUtils.isEmpty(targetDomains)) {
            log.warn("资源位{}数据库无可用活动(在线或者灰度中),资源位:{} ", posCode);
            QMonitor.recordOne("update_resource_availableActivity_db_empty_warn");
            return null;
        }

        String[] availableActivityVersionKeys = new String[targetDomains.size()];
        int i = 0;
        for (PromoteActivityHistoryDomain promoteActivityHistoryDomain : targetDomains) {
            availableActivityVersionKeys[i++] = getActivityCacheKey(promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion());
        }
        return availableActivityVersionKeys;

    }

    /**
     * 手动触发数据同步
     */
    public boolean cacheConsistencyCheck(String posCode) {
        ResourcePositionDomain domain = resourcePositionService.selectOneByCode(posCode);
        cacheConsistencyCheck(domain);
        return true;
    }

    /**
     * 校验资源位以及其下的可用活动的数据一致性，并保持一致，以及报警
     */
    public void cacheConsistencyCheck(ResourcePositionDomain resourcePositionDomain) {
        //查询所有活动的版本信息,并同步到缓存ResourcePositionDomain
        List<PromoteActivityHistoryDomain> targetDomains = getOnlineGrayActivityHistories(resourcePositionDomain.getCode());
        if (CollectionUtils.isEmpty(targetDomains)) {
            log.info("资源位{}下无可用活动(在线或者灰度中),资源位:{} 清空资源位配置信息", resourcePositionDomain.getCode());
            //清空资源位配置信息
            clearPositionAvailableActivityValues(resourcePositionDomain.getCode());
            return;
        }
        Set<String> availableActivityVersions = new HashSet<>(targetDomains.size());
        for (PromoteActivityHistoryDomain promoteActivityHistoryDomain : targetDomains) {
            try {
                //更新活动信息到缓存
                syncActivityHistoryToCache(promoteActivityHistoryDomain);
//                gobrsFacade.loadRule(promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion(), false);
                //收集当前资源位可用的活动以及版本信息
                availableActivityVersions.add(getActivityCacheKey(promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion()));
            } catch (Throwable throwable) {
                QMonitor.recordOne("update_resource_availableActivityVersions_error");
                log.error("资源位{}搜集活动信息报错 活动code:{} 活动版本:{}", resourcePositionDomain.getCode(), promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion());
            }
        }
        updateCacheAvailableActivities(resourcePositionDomain.getCode(), availableActivityVersions);
    }


    /**
     * 更新到缓存
     */
    public void updateCacheAvailableActivities(String posCode, Set<String> activityVersionConfig) {
        String posKey = getActivityListStrKey(posCode);
        String value = StringUtils.join(activityVersionConfig, ",");
        log.info("资源位可用活动配置，资源位缓存key:{} 缓存值:{}", posKey, value);
        systemCacheManager.set(posKey, value);
    }

    public void clearPositionAvailableActivityValues(String posCode) {
        String posKey = getActivityListStrKey(posCode);
        String value = "";
        log.info("资源位清空可用资源位，资源位:{}", posCode);
        systemCacheManager.set(posKey, value);
    }


    public void syncActivityHistoryToCache(PromoteActivityHistoryDomain promoteActivityHistoryDomain) {
        String cacheKey = getActivityCacheKey(promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion());
        String cacheJsonStr = redisManager.get(cacheKey);
        //构建缓存信息
        ActivityHistoryCacheInfo cacheInfo = buildCheInfoFromDb(promoteActivityHistoryDomain);
        String dbJsonStr = JsonUtils.toJson(cacheInfo);
        if (Objects.equals(cacheJsonStr, dbJsonStr)) {
            log.info("活动信息缓存与数据库数据一致,不更新缓存 活动编码:{} 版本:{}", promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion());
            return;
        }
        String result = systemCacheManager.set(cacheKey, dbJsonStr);
        log.info("更新活动缓存，是否OK {}", result);

    }

    public ActivityHistoryCacheInfo buildCheInfoFromDb(PromoteActivityHistoryDomain promoteActivityHistoryDomain) {
        ActivityHistoryCacheInfo cacheInfo = new ActivityHistoryCacheInfo();
        cacheInfo.setActivityHistoryDomain(promoteActivityHistoryDomain);
        List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains = selectStrategyHistoryListByCodeVersion(promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion());
        cacheInfo.setStrategyHistoryDomains(strategyHistoryDomains);
        return cacheInfo;
    }

    private List<PromoteActivityStrategyHistoryDomain> selectStrategyHistoryListByCodeVersion(String code, Integer version) {
        Example example = new Example(PromoteActivityStrategyHistoryDomain.class);
        example.createCriteria().andEqualTo("activityCode", code).andEqualTo("activityVersion", version);
        return mybatisManager.selectStrategyHistoryByExample(example);
    }

    private ActivityHistoryCacheInfo buildCheInfoFromDb(String activityCode, Integer version) {
        PromoteActivityHistoryDomain activityHistoryDomain = selectByCode(activityCode, version);
        return buildCheInfoFromDb(activityHistoryDomain);
    }

    private PromoteActivityHistoryDomain selectByCode(String code, Integer version) {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("code", code).andEqualTo("version", version);
        return mybatisManager.selectOneActivityHistoryByExample(example);
    }


    @Transactional(rollbackFor = Exception.class)
    public Boolean activityOnlineWrapper(ActivityStatusChangeDto activityStatusChangeDto, MoFangUser moFangUser) {
        String lockKey = "ACTIVITY_UPDATE_STATUS_" + activityStatusChangeDto.getCode();
        return new RedisLockTemplate<ActivityStatusChangeDto, Boolean>() {

            @SneakyThrows
            @Override
            public Boolean process(ActivityStatusChangeDto activityStatusChangeDto) {
                return activityOnline(activityStatusChangeDto, moFangUser);
            }

            @SneakyThrows
            @Override
            public Boolean notGetLockProcess(ActivityStatusChangeDto updateStatusParam) {
                QMonitor.recordOne("activity_update_status_repeat_operation");
                throw new ServiceException(ErrorEnum.REPEAT_OPERATION.getCode(), ErrorEnum.REPEAT_OPERATION.getMessage());
            }
        }.redisLockReturn(redisManager.getSedis3(), lockKey, lockActivityUpdateStatusTimeOut, activityStatusChangeDto);
    }


    @Transactional(rollbackFor = Exception.class)
    public Boolean activityOfflineWrapper(ActivityStatusChangeDto activityStatusChangeDto, MoFangUser moFangUser) {
        String lockKey = "ACTIVITY_UPDATE_STATUS_" + activityStatusChangeDto.getCode();
        return new RedisLockTemplate<ActivityStatusChangeDto, Boolean>() {

            @SneakyThrows
            @Override
            public Boolean process(ActivityStatusChangeDto activityStatusChangeDto) {
                return activityOffline(activityStatusChangeDto, moFangUser);
            }

            @SneakyThrows
            @Override
            public Boolean notGetLockProcess(ActivityStatusChangeDto updateStatusParam) {
                QMonitor.recordOne("activity_update_status_repeat_operation");
                throw new ServiceException(ErrorEnum.REPEAT_OPERATION.getCode(), ErrorEnum.REPEAT_OPERATION.getMessage());
            }
        }.redisLockReturn(redisManager.getSedis3(), lockKey, lockActivityUpdateStatusTimeOut, activityStatusChangeDto);
    }

    List<PromoteActivityHistoryDomain> selectListByCodeStatus(String code, String status) {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("code", code).andEqualTo("status", status);
        return mybatisManager.selectActivityHistoryByExample(example);
    }

    /**
     * 活动上线:灰度中到已上线;回滚到指定版本
     */

    private Boolean activityOnline(ActivityStatusChangeDto activityStatusChangeDto, MoFangUser moFangUser) throws ServiceException {
        PromoteActivityHistoryDomain activityHistoryDomain = selectByCode(activityStatusChangeDto.getCode(), activityStatusChangeDto.getVersion());
        ActivityStatusEnum activityStatusEnum = ActivityStatusEnum.getEnumByCode(activityHistoryDomain.getStatus());
        if (activityStatusEnum == ActivityStatusEnum.ONLINE) {
            throw new ServiceException(ErrorEnum.ACTIVITY_STATUS_ONLINE.getCode(), ErrorEnum.ACTIVITY_STATUS_ONLINE.getMessage());
        }
        if (!(ActivityStatusEnum.GRAY == activityStatusEnum || ActivityStatusEnum.OFFLINE == activityStatusEnum)) {
            throw new ServiceException(ErrorEnum.ACTIVITY_STATUS_ONLINE_STATUS_CHECK_ERROR.getCode(), ErrorEnum.ACTIVITY_STATUS_ONLINE_STATUS_CHECK_ERROR.getMessage());
        }

        PromoteActivityHistoryDomain param = new PromoteActivityHistoryDomain();
        param.setCode(activityStatusChangeDto.getCode());
        param.setStatus(ActivityStatusEnum.ONLINE.getCode());
        List<PromoteActivityHistoryDomain> alreadyOnlineActivities = selectListByCodeStatus(activityStatusChangeDto.getCode(), ActivityStatusEnum.ONLINE.getCode());
        if (alreadyOnlineActivities != null && alreadyOnlineActivities.size() > 1) {
            throw new ServiceException(ErrorEnum.ACTIVITY_STATUS_ONLINE_ONLINE_ACTIVITIES_COUNT_CHECK_ERROR.getCode(), ErrorEnum.ACTIVITY_STATUS_ONLINE_ONLINE_ACTIVITIES_COUNT_CHECK_ERROR.getMessage());
        }
        //已上线活动设置为下线状态
        if (CollectionUtils.isNotEmpty(alreadyOnlineActivities)) {
            for (PromoteActivityHistoryDomain promoteActivityHistoryDomain : alreadyOnlineActivities) {
                PromoteActivityHistoryDomain pendingTarget = PromoteActivityHistoryDomain.builder().id(promoteActivityHistoryDomain.getId()).status(ActivityStatusEnum.OFFLINE.getCode()).updateTime(new Date()).lastModifier(moFangUser.getUserId()).build();
                mybatisManager.updateByPrimaryKeySelective(pendingTarget);
                //更新缓存
                updateActivityAllCache(promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion());
            }
        }

        //将当前活动设置为在线
        PromoteActivityHistoryDomain pendingDomain = PromoteActivityHistoryDomain.builder().id(activityHistoryDomain.getId()).updateTime(new Date()).lastModifier(moFangUser.getUserId()).status(ActivityStatusEnum.ONLINE.getCode()).build();
        mybatisManager.updateByPrimaryKeySelective(pendingDomain);
        ApplicationUtil.configurableApplicationContext.publishEvent(new NocEvent(activityHistoryDomain, ActivityEventEnum.ONLINE.getCode(), moFangUser.getUserId()));
        //更新资源位最后修改人
        resourcePositionService.updateResourceUpdater(activityStatusChangeDto.getCode(), moFangUser);
        return true;
    }

    /**
     * 活动下线，更新数据库以及缓存(活动本身以及资源位下可用活动)
     */
    public Boolean activityOffline(ActivityStatusChangeDto updateStatusDto, MoFangUser moFangUser) throws ServiceException {
        //前置状态必须是灰度中.
        PromoteActivityHistoryDomain activityHistoryDomain = selectByCode(updateStatusDto.getCode(), updateStatusDto.getVersion());
        ActivityStatusEnum activityStatusEnum = ActivityStatusEnum.getEnumByCode(activityHistoryDomain.getStatus());
        //已经是离线状态
        if (activityStatusEnum == ActivityStatusEnum.OFFLINE) {
            throw new ServiceException(ErrorEnum.ACTIVITY_STATUS_ALREADY_OFFLINE.getCode(), ErrorEnum.ACTIVITY_STATUS_ALREADY_OFFLINE.getMessage());
        }
        // 只有上线状态和灰度状态才可以下线
        if (!Lists.newArrayList(ActivityStatusEnum.ONLINE, ActivityStatusEnum.GRAY).contains(activityStatusEnum)) {
            throw new ServiceException(ErrorEnum.ACTIVITY_STATUS_NOT_ONLINE_ERROR.getCode(), ErrorEnum.ACTIVITY_STATUS_NOT_ONLINE_ERROR.getMessage());
        }

        //更新资源位最后修改人
        resourcePositionService.updateResourceUpdater(updateStatusDto.getCode(), moFangUser);

        PromoteActivityHistoryDomain pendingTarget = PromoteActivityHistoryDomain.builder().id(activityHistoryDomain.getId()).status(ActivityStatusEnum.OFFLINE.getCode()).updateTime(new Date()).lastModifier(moFangUser.getUserId()).build();
        int effCount = mybatisManager.updateByPrimaryKeySelective(pendingTarget);
        //更新缓存
        if (effCount > 0) {
            //活动下线
            ApplicationUtil.configurableApplicationContext.publishEvent(new NocEvent(activityHistoryDomain, ActivityEventEnum.OFFLINE.getCode(), moFangUser.getUserId()));
            return true;
        }
        return false;

    }

    public PromoteActivityHistoryDomain rollback(ActivityRollbackDto activityRollbackDto, MoFangUser moFangUser) throws ServiceException {
        //看一下目前在线的活动，不存在则报错
        PromoteActivityHistoryDomain param = new PromoteActivityHistoryDomain();
        param.setCode(activityRollbackDto.getCode());
        param.setStatus(ActivityStatusEnum.ONLINE.getCode());
        List<PromoteActivityHistoryDomain> onlines = selectListByCodeStatus(activityRollbackDto.getCode(), ActivityStatusEnum.ONLINE.getCode());
        if (onlines == null || onlines.size() != 1) {
            throw new ServiceException(ErrorEnum.ACTIVITY_STATUS_NOT_ONLINE_ERROR.getCode(), ErrorEnum.ACTIVITY_STATUS_NOT_ONLINE_ERROR.getMessage());
        }
        PromoteActivityHistoryDomain promoteActivityHistoryDomain = selectByCode(activityRollbackDto.getCode(), activityRollbackDto.getVersion());

        if (promoteActivityHistoryDomain == null || !ActivityStatusEnum.OFFLINE.getCode().equals(promoteActivityHistoryDomain.getStatus())) {
            throw new ServiceException(ErrorEnum.ACTIVITY_STATUS_ROLLBACK_STATUS_CHECK_ERROR.getCode(), ErrorEnum.ACTIVITY_STATUS_ROLLBACK_STATUS_CHECK_ERROR.getMessage());
        }
        PromoteActivityHistoryDomain onlineActivityDomain = onlines.get(0);
        //在线设置为下线;
        PromoteActivityHistoryDomain onlinePendToOfflineDomain = PromoteActivityHistoryDomain.builder().id(onlineActivityDomain.getId()).status(ActivityStatusEnum.OFFLINE.getCode()).lastModifier(moFangUser.getUserId()).updateTime(new Date()).build();
        int offlineEff = mybatisManager.updateByPrimaryKeySelective(onlinePendToOfflineDomain);

        //更新资源位最后修改人
        resourcePositionService.updateResourceUpdater(activityRollbackDto.getCode(), moFangUser);

        PromoteActivityHistoryDomain offlineToOnlineDomain = PromoteActivityHistoryDomain.builder().id(promoteActivityHistoryDomain.getId()).status(ActivityStatusEnum.ONLINE.getCode()).lastModifier(moFangUser.getUserId()).updateTime(new Date()).build();
        int onlineEff = mybatisManager.updateByPrimaryKeySelective(offlineToOnlineDomain);
        if (offlineEff > 0 && onlineEff > 0) {
            ApplicationUtil.configurableApplicationContext.publishEvent(new NocEvent(promoteActivityHistoryDomain, ActivityEventEnum.ROLLBACK.getCode(), moFangUser.getUserId()));
            return onlineActivityDomain;
        }
        throw new ServiceException(ErrorEnum.POSITION_ACTIVITY_ROLLBACK_FAIL.getCode(), ErrorEnum.POSITION_ACTIVITY_ROLLBACK_FAIL.getMessage());
    }

    /**
     * 规则校验 活动变更之后, 检查生效
     */
    public void ruleConsistencyCheck() throws ServiceException {
        List<PromoteActivityHistoryDomain> availableActivityHistoryDomains = getAvailablePromoteActivityHistoryDomains();
        boolean success = true;
        for (PromoteActivityHistoryDomain promoteActivityHistoryDomain : availableActivityHistoryDomains) {
            try {
                gobrsFacade.loadRule(promoteActivityHistoryDomain.getCode(), promoteActivityHistoryDomain.getVersion(), false);
            } catch (Throwable throwable) {
                success = false;
                QMonitor.recordOne("resource.application.rule.consistency.check.error");
                log.error("resource.application.ready.init.gobrs.strategy.error", throwable);
            }
        }
        if (!success) {
            throw new ServiceException(ErrorEnum.SYS_INIT_ERROR.getCode(), ErrorEnum.SYS_INIT_ERROR.getMessage());
        }
        log.info("ruleConsistencyCheck 正常完成");
    }

    public void autoOffline() {
        //找到当天在线的， 但是活动时间
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("status", ActivityStatusEnum.ONLINE.getCode())
                .andLessThan("endTime", new Date());
        List<PromoteActivityHistoryDomain> domains = mybatisManager.selectActivityHistoryByExample(example);
        if (CollectionUtils.isEmpty(domains)) {
            log.info("autoOffline 当前可下线的活动为空");
            return;
        }
        for (PromoteActivityHistoryDomain activityHistoryDomain : domains) {
            ActivityStatusChangeDto activityStatusChangeDto = new ActivityStatusChangeDto();
            activityStatusChangeDto.setCode(activityHistoryDomain.getCode());
            activityStatusChangeDto.setVersion(activityHistoryDomain.getVersion());
            activityStatusChangeDto.setUpdateReason("到期自动下线");

            MoFangUser moFangUser = new MoFangUser();
            moFangUser.setUserId("system");

            //更新数据库
            activityOfflineWrapper(activityStatusChangeDto, moFangUser);
            //更新缓存
            //更新数据库并同步到缓存
            updateActivityAllCache(activityStatusChangeDto.getCode(), activityStatusChangeDto.getVersion());
            log.info("活动 activityCode:{} version:{} 完成自动上下线", activityStatusChangeDto.getCode(), activityStatusChangeDto.getVersion());
        }
    }

    public static List<String> querySlotList(String experimentNumber) {
        ABCacheManager.getInstance().preload(Lists.newArrayList(experimentNumber));
        Experiment experiment = ABCacheManager.getInstance().getExperiment(experimentNumber);
        if (Objects.isNull(experiment) || CollectionUtils.isEmpty(experiment.getVersions())) {
            return Lists.newArrayList();
        }
        ArrayList<ExpVersion> versions = experiment.getVersions();
        return versions.stream().map(ExpVersion::getCode).collect(Collectors.toList());
    }


    public List<ReplaceStrategyOptionDTO> replaceOptionLoad(String activityCode, List<String> replaceFields) throws ServiceException {
        try {
            // 查询对应resourceCode
            PromoteActivityDomain promoteActivityDomain = mybatisManager.selectOneActivityByExample(
                    Example.builder(PromoteActivityDomain.class).where(Sqls.custom().andEqualTo("code", activityCode)).build());
            if (Objects.isNull(promoteActivityDomain)) {
                throw new ServiceException(PARAM_VALID_ERROR.getCode(), PARAM_VALID_ERROR.getMessage());
            }
            List<ReplaceStrategyOptionDTO> replaceStrategyOptionDTOList = Lists.newArrayList();
            for (String replaceField : replaceFields) {
                // 获取字段对应的策略列表
                List<ReplaceStrategyOptionDTO.Strategy> strategyOptions = ReplaceStrategyOptionConfig.getByResourceCodeAndField(promoteActivityDomain.getResourceCode(), replaceField);
                replaceStrategyOptionDTOList.add(ReplaceStrategyOptionDTO.builder().field(replaceField).strategyOptions(strategyOptions).build());
            }
            return replaceStrategyOptionDTOList;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("position_replace_option_load_error, activityCode={}, replaceFields={}", activityCode, JsonUtils.toJson(replaceFields), e);
            QMonitor.recordOne("position_replace_option_load_error", ImmutableMap.of("activityCode", activityCode));
            throw new ServiceException(SYSTEM_ERROR.getCode(), SYSTEM_ERROR.getMessage());
        }
    }

    public String uploadFile(File file) throws ServiceException {
        try {
            String upload = OssUtils.upload(file.getName(), file);
            if (file != null && file.exists()) {
                file.delete();
            }
            return upload;
        } catch (InvalidNameException e) {
            throw new ServiceException(ErrorEnum.FILE_UPLOAD_FAIL.getCode(), "文件名只能包含数字、字母、下划线");
        } catch (Exception e) {
            QMonitor.recordOne("activity_uploadFile_error");
            log.error("activity_uploadFile_error:", e);
            throw new ServiceException(ErrorEnum.FILE_UPLOAD_FAIL.getCode(), ErrorEnum.FILE_UPLOAD_FAIL.getMessage());
        } finally {
            QMonitor.recordOne("activity_uploadFile");
        }
    }

    public FrontModuleVo findSchemaForFront(String positionCode, String activityCode) {
        List<Schema> schemas = ResourceModuleConfig.findSchemas(positionCode, activityCode);
        List<FrontOptionData> displayTypeList = Arrays.stream(DisplayTypeEnum.values()).map(x -> FrontOptionData.builder().label(x.getDesc()).value(x.getCode()).build()).collect(Collectors.toList());
        List<FrontOptionData> contentTypeList = schemas.stream().map(x -> FrontOptionData.builder().label(x.getDesc()).value(x.getName()).build()).collect(Collectors.toList());
        JSONObject frontInterJSONObject = new JSONObject();
        frontInterJSONObject.put("name", "frontCouponUrl");
        frontInterJSONObject.put("label", "接口地址");
        frontInterJSONObject.put("type", "input");
        JSONObject endInterJSONObject = new JSONObject();
        endInterJSONObject.put("name", "couponCode");
        endInterJSONObject.put("label", "券码");
        endInterJSONObject.put("type", "input");
        JSONObject sourceContentType = new JSONObject();
        for (Schema schema : schemas) {
            for (DisplayTypeEnum displayType : DisplayTypeEnum.values()) {
                JSONArray jr = new JSONArray();
                for (Schema.Field field : schema.getFields()) {
                    JSONObject jsonObject = mergeExtendProperties(field);
                    jr.add(jsonObject);
                }
                if (DisplayTypeEnum.FRONT_INTER.equals(displayType)) {
                    jr.add(frontInterJSONObject);
                } else if (DisplayTypeEnum.END_INTER.equals(displayType)) {
                    jr.add(endInterJSONObject);
                }
                sourceContentType.put(schema.getName() + "_" + displayType.getCode(), jr);
            }
        }
        FrontModuleVo frontModuleVo = new FrontModuleVo();
        frontModuleVo.setDisplayTypeList(displayTypeList);
        frontModuleVo.setContentTypeList(contentTypeList);
        frontModuleVo.setSourceContentType(sourceContentType);

        return frontModuleVo;
    }

    //合并显示，把extendProperties中的属性合并到jsonObject中
    private JSONObject mergeExtendProperties(Schema.Field field) {
        JSONObject extendProperties = field.getExtendProperties();
        JSONObject jsonObject = JsonUtils.fromJson(JsonUtils.toJson(field), JSONObject.class);
        if (extendProperties != null) {
            extendProperties.forEach((k, v) -> jsonObject.put(k, v));
            jsonObject.remove("extendProperties");
        }
        return jsonObject;
    }

    /**
     * 撤销审核
     *
     * @param revokeAuditDto 参数
     * @param moFangUser     用户信息
     * @return true：撤销成功
     * @throws ServiceException 业务异常
     */
    public boolean revokeAudit(RevokeAuditDto revokeAuditDto, MoFangUser moFangUser) throws ServiceException {
        // 获取资源位信息
        String resourceCode = revokeAuditDto.getResourceCode();
        String activityCode = revokeAuditDto.getActivityCode();
        PromoteActivityHistoryDomain condition = PromoteActivityHistoryDomain.builder()
                .resourceCode(resourceCode).code(activityCode).status(APPROVING.getCode()).build();
        PromoteActivityHistoryDomain activity = selectOnePromoteActivityHistoryActivity(condition);
        // 提审批者可撤销
        String qtName = moFangUser.getUserId();
        if (!activity.getLastModifier().equals(qtName)) {
            throw ServiceException.buildException(ErrorEnum.NOT_AUDIT_SUBMIT.getCode(), ErrorEnum.NOT_AUDIT_SUBMIT.getMessage());
        }
        // 调审核撤销接口
        String processId = revokeAuditDto.getProcessId();
        boolean success = oaAuditInvoker.revokeFlowOrder(qtName, processId);
        if (!success) {
            QMonitor.recordOne("activity_revoke_audit_failed");
            throw ServiceException.buildException(ErrorEnum.REVOKE_AUDIT_FAILED.getCode(), ErrorEnum.REVOKE_AUDIT_FAILED.getMessage());
        }
        // 修改活动状态
        UpdateStatusDto updateStatusDto = new UpdateStatusDto();
        updateStatusDto.setCode(activity.getCode());
        updateStatusDto.setVersion(activity.getVersion());
        updateStatusDto.setTargetActivityStatusEnum(ActivityStatusEnum.DRAFT);
        return updateStatusLock(updateStatusDto, moFangUser);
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
    public boolean changeSort(String resourceCode, String activityCode, int type, MoFangUser moFangUser) throws ServiceException {
        ActivitySortEnum enumByCode = checkBeforeSort(resourceCode, activityCode, type, moFangUser);

        //首先根据资源位resourceCode 查出来下属所有的活动activityCode
        PageHelper.startPage(1, 100);
        PromoteActivityDomain param = new PromoteActivityDomain();
        param.setResourceCode(resourceCode);

        List<PromoteActivityDomain> promoteActivityDomains = selectActivityList(param);
        //只调整在线的活动
        List<PromoteActivityDomain> onLineActivityList = promoteActivityDomains.stream()
                .filter(promoteActivityDomain -> queryOnLineActivity(promoteActivityDomain.getCode()) != null)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(onLineActivityList) || onLineActivityList.size() == 1) {
            QMonitor.recordOne("resource_no_online_activity");
            log.error("user={} 操作 resourceCode={} 活动 activityCode={}  type={}  在线活动小于等于1个", moFangUser.getUserId(), resourceCode, activityCode, type);
            throw new ServiceException(ErrorEnum.ADJUST_PRIORITY_NOT_MEET_CONDITION.getCode(), ErrorEnum.ADJUST_PRIORITY_NOT_MEET_CONDITION.getMessage());
        }

        //按照优先级升序排列
        onLineActivityList.sort(Comparator.comparing(PromoteActivityDomain::getPriority));

        if ((enumByCode == ActivitySortEnum.ASC && onLineActivityList.get(0).getCode().equals(activityCode))
                || (enumByCode == ActivitySortEnum.DESC && onLineActivityList.get(onLineActivityList.size() - 1).getCode().equals(activityCode))) {
            log.error("user={} 操作 resourceCode={} 活动 activityCode={} 已经是最小/最高优先级", moFangUser.getUserId(), resourceCode, activityCode);
            throw new ServiceException(ErrorEnum.NOT_NEED_ADJUST_PRIORITY.getCode(), ErrorEnum.NOT_NEED_ADJUST_PRIORITY.getMessage());
        }
        // 找到当前活动的位置
        // 找到当前活动的位置
        int index = IntStream.range(0, onLineActivityList.size())
                .filter(i -> onLineActivityList.get(i).getCode().equals(activityCode))
                .findFirst()
                .orElseThrow(() -> new ServiceException(ErrorEnum.SYSTEM_ERROR.getCode(), "未找到当前活动"));

        //当前需要调整的活动
        PromoteActivityDomain currActivityDomain = onLineActivityList.get(index);
        int currentSort = currActivityDomain.getPriority();

        //如果是升序，找前一个；如果是降序，找后一个
        PromoteActivityDomain prevActivityDomain = (enumByCode == ActivitySortEnum.ASC)
                ? onLineActivityList.get(index - 1)
                : onLineActivityList.get(index + 1);

        if (prevActivityDomain == null) {
            log.error("user={} 操作 resourceCode={} 活动 activityCode={} 没有找到交换顺序的节点", moFangUser.getUserId(), resourceCode, activityCode);
            throw new ServiceException(ErrorEnum.SYSTEM_ERROR.getCode(), ErrorEnum.SYSTEM_ERROR.getMessage());
        }

        int prevSort = prevActivityDomain.getPriority();
        //更新当前活动顺序和历史版本的优先级
        currActivityDomain.setPriority(prevSort);
        boolean saveCurrFlag = mybatisManager.updateByPrimaryKeySelective(currActivityDomain) > 0;
        boolean updateActivityHistorySuccess = mybatisManager.updateActivityHistoryPriority(prevSort, currActivityDomain.getCode()) > 0;
        if (!saveCurrFlag || !updateActivityHistorySuccess) {
            log.error("user={} 操作 resourceCode={} 活动 activityCode={} 更新失败", moFangUser.getUserId(), resourceCode, activityCode);
            QMonitor.recordOne("update_activity_priority_error");
            return false;
        }
        //更新当前活动的缓存
        updateCache(currActivityDomain.getCode());

        //更新后续活动顺序和历史版本的优先级
        prevActivityDomain.setPriority(currentSort);
        boolean savePrevFlag = mybatisManager.updateByPrimaryKeySelective(prevActivityDomain) > 0;
        boolean updatePrevActivityHistorySuccess = mybatisManager.updateActivityHistoryPriority(currentSort, prevActivityDomain.getCode()) > 0;
        if (!savePrevFlag || !updatePrevActivityHistorySuccess) {
            log.error("user={} 操作 resourceCode={} 活动 activityCode={} 更新失败", moFangUser.getUserId(), resourceCode, activityCode);
            QMonitor.recordOne("update_activity_priority_error");
            return false;
        }
        //更新上个活动的缓存
        updateCache(prevActivityDomain.getCode());
        return true;
    }


    /**
     * 活动更新缓存版本
     *
     * @param activityCode
     */
    private void updateCache(String activityCode) {
        // 查询出所有在线和灰度的版本更新缓存
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("code", activityCode).andIn("status", Lists.newArrayList(ActivityStatusEnum.ONLINE.getCode(), ActivityStatusEnum.GRAY.getCode()));
        List<PromoteActivityHistoryDomain> promoteActivityHistoryDomains = mybatisManager.selectActivityHistoryByExample(example);
        promoteActivityHistoryDomains.forEach(s -> updateActivityAllCache(s.getCode(), s.getVersion()));
    }

    /**
     * 改动顺序前校验
     *
     * @param resourceCode 资源位code
     * @param activityCode 活动code
     * @param type         调整顺序类型  0：降序 1：升序
     * @param moFangUser   当前用户
     * @return 操作结果
     */
    private ActivitySortEnum checkBeforeSort(String resourceCode, String activityCode, int type, MoFangUser moFangUser) throws ServiceException {
        ActivitySortEnum enumByCode = ActivitySortEnum.getByCode(type);
        if (enumByCode == null) {
            log.error("user={} 操作 resourceCode={} 活动 activityCode={} 升序降序不合法 type={}", moFangUser.getUserId(), resourceCode, activityCode, type);
            throw new ServiceException(ErrorEnum.PARAM_VALID_ERROR.getCode(), ErrorEnum.PARAM_VALID_ERROR.getMessage());
        }
        ResourcePositionDomain resourcePositionDomain = mybatisManager.selectResourcePositionByCode(resourceCode);
        if (resourcePositionDomain == null) {
            log.error("user={} 操作 resourceCode={} 活动 activityCode={} 资源位不存在", moFangUser.getUserId(), resourceCode, activityCode);
            throw new ServiceException(ErrorEnum.RESOURCE_CODE_NOT_EXITS.getCode(), ErrorEnum.RESOURCE_CODE_NOT_EXITS.getMessage());
        }
        if (!resourcePositionDomain.getResponsiblePerson().contains(moFangUser.getUserId()) && !ResourcePositionService.defaultResponsible.contains(moFangUser.getUserId())) {
            log.error("user={} 操作 resourceCode={} 活动 activityCode={} 只有资源位管理员可以调整权限", moFangUser.getUserId(), resourceCode, activityCode);
            throw new ServiceException(ErrorEnum.USER_NOT_PERMIT.getCode(), ErrorEnum.USER_NOT_PERMIT.getMessage());
        }

        //查看活动状态
        PromoteActivityHistoryDomain promoteActivityHistoryDomain = queryOnLineActivity(activityCode);
        if (promoteActivityHistoryDomain == null) {
            log.error("user={} 操作 resourceCode={} 活动 activityCode={} 非在线状态", moFangUser.getUserId(), resourceCode, activityCode);
            throw new ServiceException(ErrorEnum.ACTIVITY_STATUS_NOT_ONLINE_ERROR.getCode(), ErrorEnum.ACTIVITY_STATUS_NOT_ONLINE_ERROR.getMessage());
        }
        return enumByCode;
    }

    /**
     * @param codes: 活动code集合
     * @return
     */
    public List<PromoteActivityDomain> selectActivityListByCodes(Set<String> codes) {
        if (CollectionUtils.isEmpty(codes)) {
            return Collections.emptyList();
        }
        Example example = new Example(PromoteActivityDomain.class);
        example.createCriteria().andIn("code", codes);
        return mybatisManager.selectActivityByExample(example);
    }

    /**
     * 更新前校验
     *
     * @param promoteActivityDomain 活动信息
     * @param moFangUser            当前用户
     */
    private void checkBeforeUpdate(ActivityCreateDto activityCreateDto, PromoteActivityDomain promoteActivityDomain, MoFangUser moFangUser) throws ServiceException {
        //负责人要大于等于两个
        if (activityCreateDto.getResponsiblePerson() == null || activityCreateDto.getResponsiblePerson().size() < CommonConstant.NUM_TWO) {
            throw new ServiceException(ErrorEnum.AT_LEAST_TWO_USER.getCode(), ErrorEnum.AT_LEAST_TWO_USER.getMessage());
        }
        //活动不为空校验
        if (promoteActivityDomain == null) {
            throw new ServiceException(ErrorEnum.ACTIVITY_CODE_EXISTS.getCode(), ErrorEnum.ACTIVITY_CODE_EXISTS.getMessage());
        }
        //资源位有效性校验
        ResourcePositionDomain positionDomain = mybatisManager.selectResourcePositionByCode(activityCreateDto.getResourceCode());
        if (positionDomain == null) {
            throw new ServiceException(ErrorEnum.RESOURCE_CODE_NOT_EXITS.getCode(), ErrorEnum.RESOURCE_CODE_NOT_EXITS.getMessage());
        }

        //活动管理员
        String activityResponsiblePerson = promoteActivityDomain.getResponsiblePerson();

        //资源位管理员
        String positionResponsiblePerson = positionDomain.getResponsiblePerson();

        //产研人员
        Set<String> defaultedResponsible = resourceManagerCommonService.defaultResponsible();
        //非兜底活动 更新校验
        if (promoteActivityDomain.getDefaultFlag() == CommonConstant.NUM_ZERO) {
            if (!activityResponsiblePerson.contains(moFangUser.getUserId()) && !positionResponsiblePerson.contains(moFangUser.getUserId()) && !defaultedResponsible.contains(moFangUser.getUserId())) {
                throw new ServiceException(ErrorEnum.NO_AUTHORITY_UPDATE_DEFAULT_ACTIVITY.getCode(), ErrorEnum.NO_AUTHORITY_CREATE_DEFAULT_ACTIVITY.getMessage());
            }
        } else {
            //兜底活动只有资源位负责人或超管才能更新兜底活动
            if (!positionResponsiblePerson.contains(moFangUser.getUserId()) && !defaultedResponsible.contains(moFangUser.getUserId())) {
                throw new ServiceException(ErrorEnum.NO_AUTHORITY_UPDATE_DEFAULT_ACTIVITY.getCode(), ErrorEnum.NO_AUTHORITY_CREATE_DEFAULT_ACTIVITY.getMessage());
            }
        }
    }

    /**
     * 更新版本信息
     *
     * @param activityCreateDto
     * @throws ServiceException
     */
    private void updateActivityHistory(ActivityCreateDto activityCreateDto) throws ServiceException {
        //查询该活动下所有版本信息，更新开始和结束时间到缓存
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("code", activityCreateDto.getCode());
        List<PromoteActivityHistoryDomain> promoteActivityHistoryDomains = mybatisManager.selectActivityHistoryByExample(example);
        if (CollectionUtils.isEmpty(promoteActivityHistoryDomains)) {
            log.error("根据活动code查询活动版本信息返回为空，code={}", activityCreateDto.getCode());
            throw new ServiceException(ErrorEnum.ACTIVITY_NOT_EXIST.getCode(), ErrorEnum.ACTIVITY_NOT_EXIST.getMessage());
        }
        promoteActivityHistoryDomains.forEach(s -> {
            s.setStartTime(activityCreateDto.getStartTime());
            s.setEndTime(activityCreateDto.getEndTime());
            boolean success = mybatisManager.updateByPrimaryKeySelective(s) > 0;
            if (!success) {
                QMonitor.recordOne("update_activity_history_error");
                log.error("活动版本更新失败，promoteActivityHistory={}", JsonUtils.toJson(s));
            }
            //只有活动为在线或灰度时才需要更新缓存
            if (ActivityStatusEnum.ONLINE.getCode().equals(s.getStatus()) || ActivityStatusEnum.GRAY.getCode().equals(s.getStatus())) {
                updateActivityAllCache(s.getCode(), s.getVersion());
            }
        });
    }
}
