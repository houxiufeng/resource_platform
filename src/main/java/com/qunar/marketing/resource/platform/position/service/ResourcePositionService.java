package com.qunar.marketing.resource.platform.position.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.google.common.base.Joiner;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.invoker.OaAuditInvoker;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.model.MoFangUser;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.common.support.SystemCacheManager;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.manager.invoker.ClientVersionInvoker;
import com.qunar.marketing.resource.platform.manager.model.ClientVersionResponse;
import com.qunar.marketing.resource.platform.manager.service.ResourceManagerCommonService;
import com.qunar.marketing.resource.platform.position.config.ExternalDependencyConfig;
import com.qunar.marketing.resource.platform.position.config.IdentityStrategyConfig;
import com.qunar.marketing.resource.platform.position.config.ResourceRuleFiledConfig;
import com.qunar.marketing.resource.platform.position.config.StaticParamStrategyConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ProvinceCityMappingDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.enums.AmountTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.enums.JumpTypeEnum;
import com.qunar.marketing.resource.platform.position.enums.*;
import com.qunar.marketing.resource.platform.position.mapper.PromoteActivityMapper;
import com.qunar.marketing.resource.platform.position.mapper.ProvinceCityMappingDao;
import com.qunar.marketing.resource.platform.position.mapper.ResourcePositionMapper;
import com.qunar.marketing.resource.platform.position.model.dto.*;
import com.qunar.marketing.resource.platform.position.model.vo.OptionVo;
import com.qunar.marketing.resource.platform.position.model.vo.ProvinceCityMappingVO;
import com.qunar.marketing.resource.platform.position.model.vo.ResourcePageVo;
import com.qunar.marketing.resource.platform.position.model.vo.SearchOptionVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.*;
import static com.qunar.marketing.resource.platform.position.enums.PositionTypeEnum.GROUP;
import static com.qunar.marketing.resource.platform.position.enums.StatusUpdateEnum.RESOURCE;

/**
 * 资源位管理service
 *
 * @author xiaokai.lin
 * @date 2023/11/17 11:38
 */
@Slf4j
@Service
public class ResourcePositionService {

    @QMapConfig(value = "pos_activity_config.properties", key = "resource.position.db.query.switch", defaultValue = "false")
    private Boolean resourcePositionDbQuerySwitch;

    @QMapConfig(value = "pos_activity_config.properties", key = "default.responsible", defaultValue = "xiufeng.hou;xiaokai.lin;lifei.guo;zichengc.li;huihui.yan;yunhe.wei;shanshan.zhan;leileil.zhang")
    public static String defaultResponsible;

    @QMapConfig(value = "resource.properties", key = "filter_activity_id_set", defaultValue = "homePageyaoKa")
    private Set<String> filterActivityIdSet;

    @Resource
    private SystemCacheManager systemCacheManager;

    @Resource
    private OaAuditInvoker oaAuditInvoker;

    @Resource
    private ActivityService activityService;

    @Resource
    private MybatisManager mybatisManager;

    @Resource
    private ProvinceCityMappingDao provinceCityMappingDao;

    @Resource
    private ResourcePositionMapper resourcePositionMapper;

    @Resource
    private PromoteActivityMapper promoteActivityMapper;

    @Resource
    private ResourceManagerCommonService resourceManagerCommonService;

    @Resource
    private ClientVersionInvoker clientVersionInvoker;

    /**
     * 从缓存中读取资源位信息
     *
     * @param resourcePosCode 资源位id
     * @return 资源位配置
     */
    public ResourcePositionDomain findResourcePositionFromCache(String resourcePosCode) throws ServiceException {
        String cacheKey = getPosCacheKey(resourcePosCode);
        return Optional.ofNullable(systemCacheManager.get(cacheKey))
                .map(str -> JsonUtils.fromJson(str, ResourcePositionDomain.class))
                .orElse(null);
    }

    public List<ResourcePositionDomain> selectAllPosition() {
        return mybatisManager.selectAllResourcePosition().stream().filter(x -> !PositionStatusEnum.DELETED.getCode().equals(x.getStatus())).collect(Collectors.toList());
    }

    public ResourcePositionDomain findResourcePosition(String resourcePosCode) throws ServiceException {
        return CommonUtils.checkNotNull(findResourcePositionWithBackUp(resourcePosCode),
                String.format("资源位未找到 code: %s", resourcePosCode),
                "resource_runtime_position_not_found_error",
                new ServiceException(ErrorEnum.RESOURCE_NOT_EXIST.getCode(), ErrorEnum.RESOURCE_NOT_EXIST.getMessage()));
    }

    /**
     * 活动编辑时更新活动负责人
     *
     * @param activityCode
     * @param moFangUser
     * @return
     */
    public boolean updateResourceUpdater(String activityCode, MoFangUser moFangUser) {
        try {
            if (moFangUser == null) {
                QMonitor.recordOne("user_not_login");
                log.error("更新资源位更新人信息时，用户未登录，activityCode={}", activityCode);
                return false;
            }
            //根据活动查找对应的资源位
            PromoteActivityDomain promoteActivityDomain = activityService.selectOnePromoteActivityByCode(activityCode);
            if (promoteActivityDomain == null) {
                QMonitor.recordOne("query_activity_by_code_empty");
                log.error("根据活动code 查询活动信息为空，activityCode={}", activityCode);
                return false;
            }

            //根据活动中的资源位code查询资源位负责人
            ResourcePositionDomain resourcePositionDomain = selectOneByCode(promoteActivityDomain.getResourceCode());
            if (resourcePositionDomain == null) {
                QMonitor.recordOne("query_resource_by_code_empty");
                log.error("根据资源位code 查询资源位信息为空，resourceCode={}", activityCode);
                return false;
            }
            resourcePositionDomain.setLastModifier(moFangUser.getUserId());
            resourcePositionDomain.setUpdateTime(new Date());

            //更新资源位负责人为当前负责人
            boolean success = mybatisManager.updateByPrimaryKeySelective(resourcePositionDomain) > 0;
            if (!success) {
                QMonitor.recordOne("update_resource_updater_error");
                log.error("更新资源位更新人发生异常，resourceCode={}，userId={}", activityCode, moFangUser.getUserId());
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("更新资源位更新人信息发生异常，activityCode={},moFangUser={}", activityCode, JsonUtils.toJson(moFangUser));
            QMonitor.recordOne("update_resource_modifier_error");
            return false;
        }
    }

    /**
     * 从缓存中读取资源位信息，先缓存然后再db兜底
     */
    public ResourcePositionDomain findResourcePositionWithBackUp(String resourcePosCode) {
        try {
            ResourcePositionDomain resourcePositionFromCache = findResourcePositionFromCache(resourcePosCode);
            if (resourcePositionFromCache == null) {
                resourcePositionFromCache = mybatisManager.selectResourcePositionByCode(resourcePosCode);
            }
            return resourcePositionFromCache;
        } catch (Exception e) {
            QMonitor.recordOne("get_resource_position_domain_error");
            log.error("获取资源位信息失败:" + resourcePosCode, e);
        }
        return null;
    }


    public ResourcePositionDomain selectOneByCode(String code) {
        return mybatisManager.selectResourcePositionByCode(code);
    }

    /**
     * 添加资源位
     *
     * @param dto        资源位配置
     * @param moFangUser 魔方用户信息
     * @return true：插入成功
     */
    public int insert(ResourceInsertDto dto, MoFangUser moFangUser) throws Exception {
        // 新增前做校验
        checkBeforeInsert(dto, moFangUser);
        // 插入资源位的配置
        try {
            ResourcePositionDomain domain = buildDomain(dto, moFangUser.getUserId(), true);
            int eff = mybatisManager.insertSelective(domain);
            //更新到缓存
            syncToCache(dto.getCode());
            return eff;
        } catch (Exception e) {
            log.error("resource_position_insert_error", e);
            QMonitor.recordOne("resource_position_insert_error");
        }
        return 0;
    }

    /**
     * 新增前进行校验
     *
     * @param dto        资源位配置
     * @param moFangUser 登录用户
     * @throws Exception 异常
     */
    private void checkBeforeInsert(ResourceInsertDto dto, MoFangUser moFangUser) throws Exception {
        if (!resourceManagerCommonService.defaultResponsible().contains(moFangUser.getUserId())) {
            throw ServiceException.buildException(ErrorEnum.USER_NOT_PERMIT.getCode(), ErrorEnum.USER_NOT_PERMIT.getMessage());
        }
        // 资源位code是否重复
        String codeExist = null;
        List<ResourceCodeDto> codeList = queryCodeList(true, null);
        if (CollectionUtils.isNotEmpty(codeList)) {
            ResourceCodeDto resourcePositionDomain = codeList.stream().filter(code -> dto.getCode().equals(code.getCode())).findFirst().orElse(null);
            codeExist = resourcePositionDomain == null ? null : resourcePositionDomain.getCode();
        }
        if (codeExist != null) {
            throw ServiceException.buildException(ErrorEnum.RESOURCE_CODE_EXITS.getCode(), ErrorEnum.RESOURCE_CODE_EXITS.getMessage());
        }
        // 是否为弹窗资源位
        ResourcePopEnum enumByCode = ResourcePopEnum.getEnumByCode(dto.getType());
        if (enumByCode == null || !enumByCode.checkParam(dto)) {
            throw ServiceException.buildException(ErrorEnum.PV_OR_FREQUENCY_INVALID.getCode(), ErrorEnum.PV_OR_FREQUENCY_INVALID.getMessage());
        }
        // 部分资源位没兜底（资源位组下的资源位）
       /* String lackBackup = checkGroupCodeBackup(dto);
        if (StringUtils.isNotBlank(lackBackup)) {
            throw ServiceException.buildException(ErrorEnum.RESOURCE_NOT_HAVE_BACKUP.getCode(), String.format(ErrorEnum.RESOURCE_NOT_HAVE_BACKUP.getMessage(), lackBackup));
        }*/
        if (StringUtils.isBlank(dto.getResponsiblePerson()) || dto.getResponsiblePerson().split(SPLIT_SEMICOLON).length < 2) {
            throw new ServiceException(ErrorEnum.AT_LEAST_TWO_USER.getCode(), ErrorEnum.AT_LEAST_TWO_USER.getMessage());
        }
    }

    /**
     * 资源位是否都配了兜底（资源位组下的资源位）
     *
     * @param dto 资源位配置
     * @return 没配兜底的资源位code
     */
    private String checkGroupCodeBackup(ResourceUpdateDto dto) {
        try {
            // 判断是否为资源位组开了兜底
            String group = dto.getGroup();
            String needBackupResource = dto.getNeedBackupResource();
            if (PositionTypeEnum.COMMON.getCode().equals(group) || BackupEnum.NOT_BACKUP.getCode().equals(needBackupResource)) {
                return null;
            }
            // 每个资源位code是否配了兜底
            String lackBackup = null;
            List<String> groupResourceCodes = dto.getGroupResourceCodes();
            for (String groupResourceCode : groupResourceCodes) {
                ResourcePositionDomain domain = selectOneByCode(groupResourceCode);
                if (domain != null && StringUtils.isBlank(domain.getBackupConfigContent())) {
                    lackBackup = domain.getCode();
                    break;
                }
            }
            return lackBackup;
        } catch (Exception e) {
            log.error("check_group_code_backup_error", e);
            QMonitor.recordOne("check_group_code_backup_error");
        }
        return null;
    }

    /**
     * 更新资源位
     *
     * @param dto        资源位配置
     * @param moFangUser 魔方用户信息
     * @return true：更新成功
     */
    public int update(ResourceUpdateDto dto, MoFangUser moFangUser) throws Exception {
        ResourcePositionDomain position = mybatisManager.selectResourcePositionById(dto.getId());
        //前置校验
        preCheck(dto, moFangUser, position);

        // 更新资源位配置
        try {
            ResourcePositionDomain domain = buildDomain(dto, moFangUser.getUserId(), false);
            int eff = mybatisManager.updateByPrimaryKeySelective(domain);
            if (eff > 0) {
                syncToCache(position.getCode());
            }
            return eff;
        } catch (Exception e) {
            log.error("resource_position_update_error", e);
            QMonitor.recordOne("resource_position_update_error");
        }
        return 0;
    }

    /**
     * 资源位更新前校验
     *
     * @param dto        要更新数据
     * @param moFangUser 当前用户
     * @param position   从数据库查询出来的数据
     */
    private void preCheck(ResourceUpdateDto dto, MoFangUser moFangUser, ResourcePositionDomain position) throws ServiceException {
        //校验资源位是否存在
        if (position == null) {
            throw ServiceException.buildException(ErrorEnum.RESOURCE_NOT_EXIST.getCode(), ErrorEnum.RESOURCE_NOT_EXIST.getMessage());
        }

        //校验是否是负责人或默认管理员
        if (!position.getResponsiblePerson().contains(moFangUser.getUserId()) && !resourceManagerCommonService.defaultResponsible().contains(moFangUser.getUserId())) {
            throw ServiceException.buildException(ErrorEnum.USER_NOT_PERMIT.getCode(), ErrorEnum.USER_NOT_PERMIT.getMessage());
        }

        // 是否为弹窗资源位
        ResourcePopEnum enumByCode = ResourcePopEnum.getEnumByCode(dto.getType());
        if (enumByCode == null || !enumByCode.checkParam(dto)) {
            throw ServiceException.buildException(ErrorEnum.PV_OR_FREQUENCY_INVALID.getCode(), ErrorEnum.PV_OR_FREQUENCY_INVALID.getMessage());
        }

        // 资源组开关不可改
        if (!dto.getGroup().equals(position.getIsGroup())) {
            throw ServiceException.buildException(ErrorEnum.GROUP_NOT_ALLOW_UPDATE.getCode(), ErrorEnum.GROUP_NOT_ALLOW_UPDATE.getMessage());
        }

        // 资源位code只新增
        String groupResourceCodes = position.getGroupResourceCodes();
        //要修改的资源位code
        List<String> newGroupCodes = dto.getGroupResourceCodes();

        //数据库中的资源位code
        List<String> groupCodes = StringUtils.isEmpty(groupResourceCodes) ? Lists.newArrayList() : SPLITTER_COMMA.splitToList(groupResourceCodes);

        if (CollectionUtils.isNotEmpty(groupCodes) && CollectionUtils.isNotEmpty(newGroupCodes) && !newGroupCodes.containsAll(groupCodes)) {
            throw ServiceException.buildException(ErrorEnum.GROUP_CODES_ONLY_ADD.getCode(), ErrorEnum.GROUP_CODES_ONLY_ADD.getMessage());
        }

        if (StringUtils.isBlank(dto.getResponsiblePerson()) || dto.getResponsiblePerson().split(SPLIT_SEMICOLON).length < NUM_TWO) {
            throw new ServiceException(ErrorEnum.AT_LEAST_TWO_USER.getCode(), ErrorEnum.AT_LEAST_TWO_USER.getMessage());
        }
    }

    /**
     * 构建数据库对象
     *
     * @param dto    资源位配置
     * @param qtName Qt用户名
     * @param insert 是否插入
     * @return 数据库对象
     */
    private ResourcePositionDomain buildDomain(ResourceUpdateDto dto, String qtName, boolean insert) {
        // 复制通用属性
        ResourcePositionDomain domain = new ResourcePositionDomain();
        BeanUtils.copyProperties(dto, domain);
        String group = dto.getGroup();
        domain.setIsGroup(group);
        // List转为Str
        if (GROUP.getCode().equals(group)) {
            domain.setGroupResourceCodes(Joiner.on(SPLIT_COMMA).join(dto.getGroupResourceCodes()));
        }
        // 设置创建人员
        Date now = new Date();
        if (insert) {
            domain.setCreator(qtName);
            domain.setCreateTime(now);
        }
        // 更新修改人员
        domain.setLastModifier(qtName);
        domain.setUpdateTime(now);
        return domain;
    }

    /**
     * 根据资源位id查询资源位详情
     *
     * @param id 资源位id
     * @return 资源位详情数据
     */
    public ResourceDetailResponse queryResourceDetail(Long id, String resourceCode) {
        try {
            ResourcePositionDomain domain = null;
            if (id != null) {
                domain = mybatisManager.selectResourcePositionById(id);
            } else if (StringUtils.isNotBlank(resourceCode)) {
                domain = mybatisManager.selectResourcePositionByCode(resourceCode);
            }
            if (domain == null) {
                return null;
            }
            return buildResult(domain);
        } catch (Exception e) {
            log.error("resource_position_query_one_error", e);
            QMonitor.recordOne("resource_position_query_one_error");
        }
        return null;
    }


    /**
     * 更新到缓存
     */
    public boolean syncToCache(String resourcePositionCode) {
        return syncToCache(mybatisManager.selectResourcePositionByCode(resourcePositionCode));
    }

    public boolean syncToCache(ResourcePositionDomain resourcePositionDomain) {
        if (resourcePositionDomain == null) {
            return false;
        }
        systemCacheManager.set(getPosCacheKey(resourcePositionDomain.getCode()), JsonUtils.toJson(resourcePositionDomain));
        return true;
    }

    /**
     * 查询资源位列表
     *
     * @param dto 分页参数
     * @return 资源位列表
     */
    public ResourcePageVo queryList(ResourcePageDto dto, MoFangUser moFangUser) {
        try {
            //只查询自己负责的资源位
            if (dto.isSelfFlag() && moFangUser != null) {
                dto.setUserName(moFangUser.getUserId());
            }
            // 进行分页查询
            PageInfo<ResourcePositionDomain> pageInfo = joinTableQueryPage(dto);
            List<ResourcePositionDomain> domains = pageInfo.getList();
            if (CollectionUtils.isEmpty(domains)) {
                log.error("resource_position_dos_is_empty");
                QMonitor.recordOne("resource_position_dos_is_empty");
                return ResourcePageVo.builder().pageList(Lists.newArrayList()).totalNum(0L).build();
            }

            // 复制通用属性
            List<ResourceDetailResponse> vos = domains.stream().map(domain -> {
                ResourceDetailResponse vo = buildResult(domain);
                // 设置已上线活动
                List<PromoteActivityHistoryDomain> activityList = activityService.getOnlineActivityByCode(domain.getCode());
                if (CollectionUtils.isNotEmpty(activityList)) {
                    Map<String, String> activityMap = activityList.stream().collect(Collectors.toMap(activity -> activity.getCode(), activity -> String.valueOf(activity.getVersion()), (value1, value2) -> value1));
                    vo.setOnlineActivityMap(activityMap);

                    List<ResourceDetailResponse.ActivityVo> onlineActivityList = activityList.stream()
                            .map(s -> {
                                PromoteActivityDomain promoteActivityDomain = activityService.selectOnePromoteActivityByCode(s.getCode());
                                ResourceDetailResponse.ActivityVo activityVo = new ResourceDetailResponse.ActivityVo();
                                activityVo.setCode(s.getCode());
                                activityVo.setName(Objects.nonNull(promoteActivityDomain) ? promoteActivityDomain.getName() : s.getName());
                                activityVo.setVersion(s.getVersion());
                                return activityVo;
                            }).collect(Collectors.toList());

                    vo.setOnlineActivityList(onlineActivityList);
                }
                return vo;
            }).collect(Collectors.toList());
            // 构建返回对象
            return ResourcePageVo.builder().pageList(vos).totalNum(pageInfo.getTotal()).build();
        } catch (Exception e) {
            log.error("resource_position_query_page_error", e);
            QMonitor.recordOne("resource_position_query_page_error");
        }
        return ResourcePageVo.builder().pageList(Lists.newArrayList()).totalNum(0L).build();
    }


    /**
     * 转换格式
     *
     * @param domain
     * @return
     */
    private ResourceDetailResponse buildResult(ResourcePositionDomain domain) {
        ResourceDetailResponse response = new ResourceDetailResponse();
        BeanUtils.copyProperties(domain, response);
        if (StringUtils.isNotBlank(domain.getBiz())) {
            String business = ResourcePropertyConfig.getBusinessTypeMap().entrySet().stream().filter(entry -> entry.getValue().equals(domain.getBiz())).findFirst().orElse(null).getKey();
            response.setBizDesc(business);
        }
        response.setGroup(domain.getIsGroup());
        response.setResponsiblePerson(domain.getResponsiblePerson());
        Set<String> defaultedResponsible = resourceManagerCommonService.defaultResponsible();
        Set<String> responsiblePersonSet = Sets.newHashSet(SPLITTER_SEMICOLON.splitToList(domain.getResponsiblePerson()));
        defaultedResponsible.addAll(responsiblePersonSet);
        response.setAdministrators(defaultedResponsible);

        if (!GROUP.getCode().equals(domain.getIsGroup())) {
            return response;
        }

        List<String> subGroupCodes = SPLITTER_COMMA.splitToList(domain.getGroupResourceCodes());
        if (CollectionUtils.isEmpty(subGroupCodes)) {
            return response;
        }

        Example example = new Example(ResourcePositionDomain.class);
        example.createCriteria().andIn("code", subGroupCodes);
        List<ResourcePositionDomain> resourcePositionDomains = resourcePositionMapper.selectByExample(example);

        List<ResourceCodeDto> subGroups = resourcePositionDomains.stream()
                .map(s -> new ResourceCodeDto(s.getId(), s.getCode(), s.getName()))
                .collect(Collectors.toList());

        response.setGroupResourceCodes(subGroups);
        return response;
    }


    /**
     * 分页查询资源位列表
     *
     * @param resourcePageDto 分页参数
     * @return 资源位列表，数量总量
     */
    private PageInfo<ResourcePositionDomain> queryPage(ResourcePageDto resourcePageDto) {
        // 设置查询条件
        Example example = new Example(ResourcePositionDomain.class);
        Example.Criteria criteria = buildCommonCriteria(example);
        String code = resourcePageDto.getCode();
        if (StringUtils.isNotBlank(code)) {
            criteria.andLike("code", "%" + code.trim() + "%");
        }
        String name = resourcePageDto.getName();
        if (StringUtils.isNotBlank(name)) {
            criteria.andLike("name", "%" + name.trim() + "%");
        }
        example.setOrderByClause("id desc");
        // 设置分页查询
        PageHelper.startPage(resourcePageDto.getPageNum(), resourcePageDto.getPageSize());
        List<ResourcePositionDomain> resourceManageDos = mybatisManager.selectResourcePositionByExample(example);
        return new PageInfo<>(resourceManageDos);
    }

    private PageInfo<ResourcePositionDomain> joinTableQueryPage(ResourcePageDto resourcePageDto) {
        PageHelper.startPage(resourcePageDto.getPageNum(), resourcePageDto.getPageSize());
        List<ResourcePositionDomain> resourcePositionDomains = mybatisManager.selectResourcePositionByActiveCode(resourcePageDto);
        return new PageInfo<>(resourcePositionDomains);
    }

    /**
     * 获取资源位code列表
     *
     * @param containGroup true：含资源位组
     * @param code         需要排除的资源位code
     * @return 资源位code列表
     */
    public List<ResourceCodeDto> queryCodeList(boolean containGroup, String code) {
        try {
            // 查询资源位code
            List<ResourcePositionDomain> codeList;
            if (containGroup) {
                codeList = mybatisManager.selectAllCodeConGroup();
            } else {
                codeList = mybatisManager.selectAllCode();
            }
            // 判断且过滤code
            if (CollectionUtils.isEmpty(codeList)) {
                log.info("query_code_list_is_empty");
                QMonitor.recordOne("query_code_list_is_empty");
                return null;
            }

            return codeList.stream()
                    .filter(resourcePositionDomain -> !resourcePositionDomain.getCode().equals(code))
                    .map(resourcePositionDomain -> new ResourceCodeDto(resourcePositionDomain.getId(), resourcePositionDomain.getCode(), resourcePositionDomain.getName()))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("query_code_list_error", e);
            QMonitor.recordOne("query_code_list_error");
        }
        return null;
    }


    public void cacheConsistencyCheck() {
        List<ResourcePositionDomain> positionDomains = selectAllPosition();
        for (ResourcePositionDomain domain : positionDomains) {
            try {
                cacheConsistencyCheck(domain);
            } catch (Throwable throwable) {
                QMonitor.recordOne("cacheConsistencyCheck_position_error");
                log.error("cacheConsistencyCheck_position error", throwable);
            }
        }
    }

    public boolean cacheConsistencyCheck(String posCode) {
        ResourcePositionDomain positionDomain = selectOneByCode(posCode);
        try {
            cacheConsistencyCheck(positionDomain);
        } catch (Throwable throwable) {
            QMonitor.recordOne("cacheConsistencyCheck_position_error");
            log.error("cacheConsistencyCheck_position error", throwable);
            return false;
        }
        return true;

    }

    private void cacheConsistencyCheck(ResourcePositionDomain dbPositionDomain) {
        if (syncToCache(dbPositionDomain)) {
            log.info("cacheConsistencyCheck同步到缓存成功 code:{}", dbPositionDomain.getCode());
        } else {
            log.error("资源位不存在");
        }
    }

    public static String getPosCacheKey(String posCode) {
        return "position_" + posCode;
    }

    /**
     * 获取可选项
     *
     * @return 可选项
     */
    public OptionVo getOptions(String resourceCode) {
        try {
            OptionVo optionVo = new OptionVo();
            // 构建所属页面可选项
            List<OptionVo.Option> ownPageList = Arrays.stream(OwnPageEnum.values())
                    .map(ownPageEnum -> OptionVo.Option.builder().value(ownPageEnum.getCode()).label(ownPageEnum.getDes()).build())
                    .collect(Collectors.toList());
            optionVo.setOwnPageList(ownPageList);
            // 构建静态参数可选项
            List<OptionVo.Option> staticKeyList = StaticParamStrategyConfig.findAllStaticParamStrategy().stream()
                    .map(x -> OptionVo.Option.builder().value(x.getStrategyName()).label(x.getDescription()).options(x.getOptions()).build())
                    .collect(Collectors.toList());
            optionVo.setStaticKeyList(staticKeyList);
            // 构建金额类型可选项
            List<OptionVo.Option> amountTypeList = Arrays.stream(AmountTypeEnum.values())
                    .map(amountTypeEnum -> OptionVo.Option.builder().value(String.valueOf(amountTypeEnum.getCode())).label(amountTypeEnum.getDesc()).build())
                    .collect(Collectors.toList());
            optionVo.setAmountTypeList(amountTypeList);
            // 版本控制
            List<OptionVo.Option> versionControl = ResourceRuleFiledConfig.getResourceRuleFiled(resourceCode, "versionControl");
            optionVo.setVersionControlList(versionControl);
            // 外部依赖策略节点
            List<OptionVo.Option> externalDependency = ExternalDependencyConfig.getOptions(resourceCode);
            optionVo.setExternalDependency(externalDependency);
            // 小程序跳转类型
            List<OptionVo.Option> appletJumpTypeList = Arrays.stream(JumpTypeEnum.values())
                    .map(jumpTypeEnum -> OptionVo.Option.builder().value(jumpTypeEnum.getCode()).label(jumpTypeEnum.getDesc()).build())
                    .collect(Collectors.toList());
            optionVo.setAppletJumpTypeList(appletJumpTypeList);
            // 排序类型
            List<OptionVo.Option> sortTypeList = Arrays.stream(SortTypeEnum.values())
                    .map(sortTypeEnum -> OptionVo.Option.builder().value(sortTypeEnum.getCode()).label(sortTypeEnum.getDes()).build())
                    .collect(Collectors.toList());
            optionVo.setSortTypeList(sortTypeList);
            // 业务线选项
            List<OptionVo.Option> bizLineList = ResourcePropertyConfig.getBizLineMap().entrySet().stream()
                    .map(entry -> OptionVo.Option.builder().value(entry.getKey()).label(entry.getValue()).build())
                    .collect(Collectors.toList());
            optionVo.setBusinessTypeList(bizLineList);

            List<OptionVo.Option> iosVersions = transClientVersion(APP_PID_FLAG, IOS_PLATFORM);
            optionVo.setIosVersionList(iosVersions);

            List<OptionVo.Option> adrVersions = transClientVersion(APP_PID_FLAG, ADR_PLATFORM);
            optionVo.setAdrVersionList(adrVersions);

            List<OptionVo.Option> appletVersions = transClientVersion(APPLET_PID_FLAG, APPLET_PLATFORM);
            optionVo.setAppletVersionList(appletVersions);

            List<OptionVo.Option> identityList = IdentityStrategyConfig.identityDescMap.entrySet().stream()
                    .map(entry -> OptionVo.Option.builder().value(entry.getKey()).label(entry.getValue()).build()).collect(Collectors.toList());
            optionVo.setIdentityList(identityList);

            return optionVo;
        } catch (Exception e) {
            log.error("查询下拉选项发生异常", e);
            return null;
        }
    }

    /**
     * 客户端版本结果转换
     *
     * @param pid
     * @param platform
     * @return
     */
    private List<OptionVo.Option> transClientVersion(String pid, String platform) {
        List<ClientVersionResponse> clientVersionList = clientVersionInvoker.queryClientVersion(pid, platform);
        if (CollectionUtils.isEmpty(clientVersionList)) {
            return null;
        }
        String prefix = IOS_PLATFORM.equals(platform) ? "ios版本号：" : ADR_PLATFORM.equals(platform) ? "adr版本号：" : "小程序版本号：";
        return clientVersionList.stream()
                .map(s -> {
                    try {
                        return OptionVo.Option.builder()
                                .value(s.getVid())
                                .label(prefix + s.getVid() + "及以上版本展示(" + JodaTimeUtils.format(JodaTimeUtils.parse(s.getReleaseTime()), JodaTimeUtils.FORMAT_CHINESE) + "发布)").build();
                    } catch (Exception e) {
                        log.error("ios版本时间转换发生异常,s={}", s, e);
                        return null;
                    }
                }).collect(Collectors.toList());
    }


    /**
     * 获取设备id和设备时间戳
     *
     * @return left=uid，right=timeStamp（毫秒级）
     */
    public Pair<String, String> getUidAndTimeStamp(String cparam) {
        // 参数解析
        Cparam cParam = JsonUtils.fromJson(cparam, Cparam.class);
        if (Objects.isNull(cParam) || StringUtils.isEmpty(cParam.getUid())) {
            QMonitor.recordOne("position_exposure_log_parse_cParam_null");
            return null;
        }
        // 解析客户端时间戳
        Date date = ClientTimeParseEnum.convertDate(cParam.getVid(), cParam.getKe());
        if (Objects.isNull(date)) {
            QMonitor.recordOne("position_exposure_log_convert_date_null");
            return null;
        }
        return Pair.of(cParam.getUid(), String.valueOf(date.getTime()));
    }

    public String getDefaultResponsible() {
        return defaultResponsible;
    }


    /**
     * 一些公共的条件可以放在这里
     *
     * @param example
     * @return
     */
    private Example.Criteria buildCommonCriteria(Example example) {
        Example.Criteria criteria = example.createCriteria();
        criteria.andNotEqualTo("status", PositionStatusEnum.DELETED.getCode());
        return criteria;
    }

    /**
     * 删除资源位（只是开启删除流程）
     *
     * @param moFangUser 操作者信息
     * @param id         资源位主键id
     * @return true:成功开启删除流程
     * @throws Exception 异常
     */
    public boolean delete(MoFangUser moFangUser, Long id) throws Exception {
        // 删除前先校验
        ResourcePositionDomain position = mybatisManager.selectResourcePositionById(id);
        String qtName = moFangUser.getUserId();
        checkBeforeDelete(position, qtName);
        // 更新资源位状态
        position.setUpdateTime(new Date());
        position.setLastModifier(moFangUser.getUserId());
        position.setStatus(PositionStatusEnum.APPROVING.getCode());
        int success = mybatisManager.updateByPrimaryKeySelective(position);
        if (success == 0) {
            QMonitor.recordOne("resource_delete_update_status_error");
            throw ServiceException.buildException(ErrorEnum.MYSQL_OPERATE_ERROR.getCode(), ErrorEnum.MYSQL_OPERATE_ERROR.getMessage());
        }
        // 发起审核流程
        UpdateStatusDto updateStatusDto = new UpdateStatusDto();
        updateStatusDto.setCode(position.getCode());
        updateStatusDto.setUpdateStatus(RESOURCE.getCode());
        updateStatusDto.setUpdateReason("资源位删除，请谨慎审核");
        updateStatusDto.setTargetActivityStatusEnum(ActivityStatusEnum.APPROVING);
        return activityService.updateStatusLock(updateStatusDto, moFangUser);
    }

    /**
     * 删除前校验链
     *
     * @param position 资源位信息
     * @param qtName   操作者qt名
     * @throws Exception 异常信息
     */
    private void checkBeforeDelete(ResourcePositionDomain position, String qtName) throws Exception {
        // 判断资源位是否存在
        if (position == null) {
            throw ServiceException.buildException(ErrorEnum.RESOURCE_NOT_EXIST.getCode(), ErrorEnum.RESOURCE_NOT_EXIST.getMessage());
        }
        // code被资源位组引用
        String code = position.getCode();
        Example example = new Example(ResourcePositionDomain.class);
        Example.Criteria criteria = example.createCriteria();
        criteria.andLike("groupResourceCodes", "%" + code.trim() + "%");
        int count = mybatisManager.selectResourcePositionCountByExample(example);
        if (count > 0) {
            throw ServiceException.buildException(ErrorEnum.RESOURCE_GROUP_QUOTE.getCode(), ErrorEnum.RESOURCE_GROUP_QUOTE.getMessage());
        }
        // 有效资源位组不可删除
        boolean isGroup = GROUP.getCode().equals(position.getIsGroup());
        if (isGroup && StringUtils.isNotBlank(position.getGroupResourceCodes())) {
            throw ServiceException.buildException(ErrorEnum.EFFECTIVE_RESOURCE_GROUP.getCode(), ErrorEnum.EFFECTIVE_RESOURCE_GROUP.getMessage());
        }
        // 非负责人员不可删除
        String permitUser = SPLITTER_SEMICOLON.splitToList(position.getResponsiblePerson())
                .stream().filter(person -> person.equals(qtName)).findFirst().orElse(null);
        if (StringUtils.isBlank(permitUser)) {
            throw ServiceException.buildException(ErrorEnum.USER_NOT_PERMIT.getCode(), ErrorEnum.USER_NOT_PERMIT.getMessage());
        }
        // 上线灰度活动不可删除
        List<PromoteActivityHistoryDomain> onlineGrayActivityHistories = activityService.getOnlineGrayActivityHistories(position.getCode());
        if (CollectionUtils.isNotEmpty(onlineGrayActivityHistories)) {
            throw ServiceException.buildException(ErrorEnum.RESOURCE_EXIST_GRAY_ONLINE_ACTIVITY.getCode(), ErrorEnum.RESOURCE_EXIST_GRAY_ONLINE_ACTIVITY.getMessage());
        }
    }

    /**
     * @param revokeAuditDto 参数
     * @param moFangUser     用户信息
     * @return true:撤销成功
     * @throws Exception 业务异常
     */
    public boolean revokeAudit(RevokeAuditDto revokeAuditDto, MoFangUser moFangUser) throws Exception {
        // 获取资源位信息
        String resourceCode = revokeAuditDto.getResourceCode();
        ResourcePositionDomain position = mybatisManager.selectResourcePositionByCode(resourceCode);
        // 提审批者可撤销
        String qtName = moFangUser.getUserId();
        if (!position.getLastModifier().equals(qtName)) {
            throw ServiceException.buildException(ErrorEnum.NOT_AUDIT_SUBMIT.getCode(), ErrorEnum.NOT_AUDIT_SUBMIT.getMessage());
        }
        // 调审核撤销接口
        String processId = revokeAuditDto.getProcessId();
        boolean success = oaAuditInvoker.revokeFlowOrder(qtName, processId);
        if (!success) {
            QMonitor.recordOne("resource_revoke_audit_failed");
            throw ServiceException.buildException(ErrorEnum.REVOKE_AUDIT_FAILED.getCode(), ErrorEnum.REVOKE_AUDIT_FAILED.getMessage());
        }
        // 更新资源位状态
        position.setUpdateTime(new Date());
        position.setLastModifier(moFangUser.getUserId());
        position.setStatus(PositionStatusEnum.NORMAL.getCode());
        return mybatisManager.updateByPrimaryKeySelective(position) > 0;
    }

    /**
     * 返回城市列表接口
     */
    public ProvinceCityMappingVO provinceCityMapping() {
        List<ProvinceCityMappingDomain> provinceCityMappingDomains = provinceCityMappingDao.selectAll();
        if (CollectionUtils.isEmpty(provinceCityMappingDomains)) {
            return null;
        }

        Map<String, List<String>> provinceMap = Maps.newHashMap();
        for (ProvinceCityMappingDomain provinceCityMappingDomain : provinceCityMappingDomains) {
            provinceMap.computeIfAbsent(provinceCityMappingDomain.getProvince(), k -> Lists.newArrayList()).add(provinceCityMappingDomain.getCity());
        }
        ProvinceCityMappingVO provinceCityMappingVO = new ProvinceCityMappingVO();

        List<ProvinceCityMappingVO.ProvinceVO> provinceCityList = Lists.newArrayList();
        for (Map.Entry<String, List<String>> entry : provinceMap.entrySet()) {
            ProvinceCityMappingVO.ProvinceVO provinceVO = new ProvinceCityMappingVO.ProvinceVO();
            provinceVO.setTitle(entry.getKey());
            provinceVO.setValue(entry.getKey());
            provinceVO.setKey(entry.getKey());

            List<String> cityList = entry.getValue();
            if (CollectionUtils.isEmpty(cityList)) {
                provinceCityList.add(provinceVO);
                continue;
            }

            List<ProvinceCityMappingVO.CityVO> children = Lists.newArrayList();
            cityList.stream().filter(StringUtils::isNotBlank).forEach(s -> {
                ProvinceCityMappingVO.CityVO cityVO = new ProvinceCityMappingVO.CityVO();
                cityVO.setTitle(s);
                cityVO.setValue(s);
                cityVO.setKey(s);
                children.add(cityVO);
            });

            provinceVO.setChildren(children);
            provinceCityList.add(provinceVO);
        }

        provinceCityMappingVO.setCityList(provinceCityList);
        return provinceCityMappingVO;
    }

    /**
     * 资源位列表搜索框
     *
     * @return
     */
    public SearchOptionVo searchOptions() {
        SearchOptionVo optionVo = new SearchOptionVo();
        List<SearchOptionVo.Option> bizLineList = ResourcePropertyConfig.getBusinessTypeMap().entrySet().stream()
                .map(entry -> SearchOptionVo.Option.builder().label(entry.getKey()).value(entry.getValue()).build())
                .collect(Collectors.toList());
        optionVo.setBizList(bizLineList);

        List<ResourcePositionDomain> resourcePositionDomains = resourcePositionMapper.selectAll();
        List<SearchOptionVo.Option> resourcePositionCodeList = resourcePositionDomains.stream()
                .map(resourcePosition -> SearchOptionVo.Option.builder().label(resourcePosition.getCode()).value(resourcePosition.getCode()).build())
                .collect(Collectors.toList());
        optionVo.setResourceCodeList(resourcePositionCodeList);

        List<SearchOptionVo.Option> resourcePositionNameList = resourcePositionDomains.stream()
                .map(resourcePosition -> SearchOptionVo.Option.builder().label(resourcePosition.getName()).value(resourcePosition.getName()).build())
                .collect(Collectors.toList());
        optionVo.setResourceNameList(resourcePositionNameList);

        List<PromoteActivityDomain> promoteActivityDomains = promoteActivityMapper.selectAll();
        List<SearchOptionVo.Option> activityCodeList = promoteActivityDomains.stream()
                .map(activity -> SearchOptionVo.Option.builder().label(activity.getCode()).value(activity.getCode()).build())
                .collect(Collectors.toList());
        optionVo.setActivityCodeList(activityCodeList);

        return optionVo;
    }

    /**
     * 活动id过滤
     *
     * @param activityId
     * @return
     */
    public boolean filterActivityId(String activityId) {
        if (filterActivityIdSet.contains(activityId)) {
            QMonitor.recordOne("get_available_coupon_activity_id_filter");
            return false;
        }
        return true;
    }


}
