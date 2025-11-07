package com.qunar.marketing.resource.platform.position.service;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.api.RedisLockTemplate;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.model.MoFangUser;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.RuleExpression;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourceWhiteUserDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.WhiteUserParam;
import com.qunar.marketing.resource.platform.position.model.dto.ActivityStrategyUpdateDto;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.tc.qconfig.client.spring.QTableConfig;
import qunar.tc.qmq.Message;
import qunar.tc.qmq.MessageProducer;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;
import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.LOCK_WHITE_USER;
import static com.qunar.marketing.resource.platform.common.util.CommonUtils.getWhiteUserKey;

/**
 * 白名单实现
 *
 * @author xiaokai.lin
 * @date 2024/9/25 20:23
 */
@Slf4j
@Service
public class WhiteUserService {

    public static final String ACTIVITY = "activity";

    public static final String STRATEGY = "strategy";

    @Resource
    private RedisManager redisManager;

    @Resource
    private ActivityService activityService;

    @Resource
    private MessageProducer messageProducer;

    @Resource
    private MybatisManager mybatisManager;

    @Resource(name = "commonExecutor")
    private ExecutorService commonExecutor;

    @Value("${flight.user.operation.activity.change.subject}")
    private String subjectflight;

    @QTableConfig("resource_white_user.t")
    private static Map<String, UserRequestContext> whiteUserMap;

    @QMapConfig(value = "resource.properties", key = "lock_white_user_expire", defaultValue = "2000")
    private static int lockWhiteUserExpire;

    @QMapConfig(value = "resource.properties", key = "cache_white_user_expire", defaultValue = "1800")
    private static int cacheWhiteUserExpire;

    @QMapConfig(value = "resource.properties", key = "white_user_jump_strategy", defaultValue = "identify")
    public static List<String> whiteUserJumpStrategy;

    /**
     * 添加白名单
     *
     * @param whiteUserParam 参数
     * @param moFangUser     qt名
     * @return true：添加成功
     * @throws ServiceException 业务异常
     */
    public Integer addWhiteUser(WhiteUserParam whiteUserParam, MoFangUser moFangUser) throws ServiceException {
        String userSeq = whiteUserParam.getUserSeq();
        Integer newVersion = activityService.saveDraft(whiteUserParam, moFangUser);
        whiteUserParam.setNewVersion(newVersion);
        Set<String> userSeqSet;
        // 用户编码为空（自动加白名单）
        if (StringUtils.isBlank(userSeq)) {
            userSeqSet = getOperatorInfo(whiteUserParam, moFangUser);
        } else {
            // 用户编码不为空（切分后保存）
            Iterable<String> iterable = SPLITTER_COMMA.trimResults().split(userSeq);
            userSeqSet = ImmutableSet.copyOf(iterable);
        }
        List<CompletableFuture<Boolean>> futures = userSeqSet.stream().map(seq ->
                CompletableFuture.supplyAsync(() -> {
                    WhiteUserParam param = new WhiteUserParam();
                    BeanUtils.copyProperties(whiteUserParam, param);
                    param.setUserSeq(seq);
                    return saveWhiteLock(param);
                }, commonExecutor)).collect(Collectors.toList());
        boolean success = futures.stream().allMatch(CompletableFuture::join);
        return success ? newVersion : -1;
    }

    /**
     * 获取用户uid/openId
     *
     * @param whiteUserParam 参数
     * @param moFangUser     qt名
     * @return uid/openId
     * @throws ServiceException 业务异常
     */
    public Set<String> getOperatorInfo(WhiteUserParam whiteUserParam, MoFangUser moFangUser) throws ServiceException {
        // 查询资源位
        String resourceCode = whiteUserParam.getResourceCode();
        ResourcePositionDomain resourcePosition = mybatisManager.selectResourcePositionByCode(resourceCode);
        if (resourcePosition == null) {
            QMonitor.recordOne("get_operator_info_resource_not_exist");
            throw new ServiceException(ErrorEnum.RESOURCE_NOT_EXIST.getCode(), ErrorEnum.RESOURCE_NOT_EXIST.getMessage());
        }
        // 获取映射表
        UserRequestContext userRequestContext = whiteUserMap.get(moFangUser.getUserId());
        if (userRequestContext == null) {
            QMonitor.recordOne("get_operator_info_failed");
            throw new ServiceException(ErrorEnum.NOT_GET_OPERATOR_INFO.getCode(), ErrorEnum.NOT_GET_OPERATOR_INFO.getMessage());
        }

        boolean allBlank = StringUtils.isAllBlank(userRequestContext.getUid(), userRequestContext.getOpenId());
        if (allBlank) {
            QMonitor.recordOne("get_operator_info_failed");
            throw new ServiceException(ErrorEnum.NOT_GET_OPERATOR_INFO.getCode(), ErrorEnum.NOT_GET_OPERATOR_INFO.getMessage());
        }
        return Sets.newHashSet(userRequestContext.getUid(), userRequestContext.getOpenId());
    }

    /**
     * 加锁保存白名单
     *
     * @param whiteUserParam 参数
     * @return true：保存成功
     */
    public Boolean saveWhiteLock(WhiteUserParam whiteUserParam) {
        String userSeq = whiteUserParam.getUserSeq();
        String lockKey = String.format(LOCK_WHITE_USER, userSeq);
        return new RedisLockTemplate<WhiteUserParam, Boolean>() {
            @SneakyThrows
            @Override
            public Boolean process(WhiteUserParam param) {
                return saveWhiteUser(param);
            }

            @SneakyThrows
            @Override
            public Boolean notGetLockProcess(WhiteUserParam param) {
                throw new ServiceException(ErrorEnum.SAVE_WHITE_USER_TIMEOUT.getCode(), ErrorEnum.SAVE_WHITE_USER_TIMEOUT.getMessage());
            }
        }.redisLockReturn(redisManager.getSedis3(), lockKey, lockWhiteUserExpire, whiteUserParam);
    }

    /**
     * 保存白名单
     *
     * @param whiteUserParam 参数
     * @return true：保存成功
     * @throws ServiceException 业务异常
     */
    public boolean saveWhiteUser(WhiteUserParam whiteUserParam) throws ServiceException {
        String userSeq = whiteUserParam.getUserSeq();
        try {
            // 白名单策略
            Integer whiteIndex = whiteUserParam.getWhiteIndex();
            List<ActivityStrategyUpdateDto> strategyList = whiteUserParam.getStrategyUpdateDtos();
            ActivityStrategyUpdateDto activityStrategyUpdateDto = strategyList.get(whiteIndex);
            // 保存数据
            boolean success = saveDb(whiteUserParam, activityStrategyUpdateDto);
            // 刷新缓存
            if (success) {
                saveCache(whiteUserParam, activityStrategyUpdateDto);
            }
            return success;
        } catch (Exception e) {
            log.error("save_white_user_error, userSeq:{}", userSeq, e);
            throw new ServiceException(ErrorEnum.SAVE_WHITE_USER_ERROR.getCode(), ErrorEnum.SAVE_WHITE_USER_ERROR.getMessage());
        }
    }

    /**
     * 保存数据
     *
     * @param whiteUserParam 白名单参数
     * @param whiteStrategy  白名单策略
     * @return true:保存成功
     */
    private boolean saveDb(WhiteUserParam whiteUserParam, ActivityStrategyUpdateDto whiteStrategy) {
        // 查询白名单
        String userSeq = whiteUserParam.getUserSeq();
        Example example = new Example(ResourceWhiteUserDomain.class);
        example.createCriteria().andEqualTo("userSeq", userSeq);
        List<ResourceWhiteUserDomain> whiteUserList = mybatisManager.selectResourceWhiteUserByExample(example);
        // 更新白名单
        if (CollectionUtils.isNotEmpty(whiteUserList)) {
            ResourceWhiteUserDomain resourceWhiteUser = whiteUserList.get(0);
            buildWhiteUser(resourceWhiteUser, whiteUserParam, whiteStrategy);
            return mybatisManager.updateByPrimaryKeySelective(resourceWhiteUser) > 0;
        }
        // 新增白名单
        ResourceWhiteUserDomain resourceWhiteUser = new ResourceWhiteUserDomain();
        resourceWhiteUser.setUserSeq(userSeq);
        buildWhiteUser(resourceWhiteUser, whiteUserParam, whiteStrategy);
        return mybatisManager.insertSelective(resourceWhiteUser) > 0;
    }

    /**
     * 构建表数据
     *
     * @param whiteUser      表数据
     * @param whiteUserParam 白名单参数
     * @param whiteStrategy  白名单策略
     */
    private void buildWhiteUser(ResourceWhiteUserDomain whiteUser, WhiteUserParam whiteUserParam, ActivityStrategyUpdateDto whiteStrategy) {
        whiteUser.setActivityCode(whiteUserParam.getCode());
        whiteUser.setResourceCode(whiteUserParam.getResourceCode());
        whiteUser.setActivityVersion(whiteUserParam.getNewVersion());
        whiteUser.setDisplayType(whiteStrategy.getDisplayType());
        whiteUser.setStaticContentType(whiteStrategy.getStaticContentType());
        whiteUser.setStaticContent(JsonUtils.toJson(whiteStrategy.getStaticContent()));
        whiteUser.setCrowdConfig(whiteStrategy.getCrowdCondition() == null ? "" : JsonUtils.toJson(whiteStrategy.getCrowdCondition()));
        whiteUser.setRuleConfig(whiteStrategy.getRuleExpression() == null ? "" : JsonUtils.toJson(whiteStrategy.getRuleExpression()));
        whiteUser.setGroupBackUpImage(whiteStrategy.getGroupBackUpImage());
        whiteUser.setRotationInterval(whiteStrategy.getRotationInterval());
        whiteUser.setJumpType(whiteStrategy.getJumpType());
        whiteUser.setJumpUrl(whiteStrategy.getJumpUrl());
        whiteUser.setUpdateTime(new Date());
    }

    /**
     * 缓存数据
     *
     * @param whiteUserParam 白名单参数
     * @param whiteStrategy  白名单策略
     */
    private void saveCache(WhiteUserParam whiteUserParam, ActivityStrategyUpdateDto whiteStrategy) {
        // 获取参数
        String code = whiteUserParam.getCode();
        String userSeq = whiteUserParam.getUserSeq();
        CrowdCondition condition = whiteStrategy.getCrowdCondition();
        RuleExpression ruleExpression = whiteStrategy.getRuleExpression();
        // 获取版本号
        Integer version = whiteUserParam.getNewVersion();
        // 加载策略
        String activityCode = whiteUserParam.getCode();
        Message message = messageProducer.generateMessage(subjectflight);
        message.setProperty("activityCode", activityCode);
        message.setProperty("version", version);
        messageProducer.sendMessage(message);
        // 缓存数据
        String redisKey = getWhiteUserKey(userSeq);
        ImmutableMap<String, String> cacheInfos = buildCacheInfos(code, version, condition, ruleExpression);
        redisManager.hmset(redisKey, cacheInfos);
        redisManager.expire(redisKey, cacheWhiteUserExpire);
        log.info("白名单活动策略redis写入成功, redisKey={}, userSeq={}, activityCode={}, version={}", redisKey, userSeq, activityCode, version);
    }

    /**
     * 构建缓存数据
     *
     * @param code      活动code
     * @param version   活动版本
     * @param condition 策略条件
     * @return 缓存数据
     */
    private ImmutableMap<String, String> buildCacheInfos(String code, Integer version, CrowdCondition condition, RuleExpression ruleExpression) {
        // 查询活动信息
        Example example = new Example(PromoteActivityHistoryDomain.class);
        Example.Criteria criteria = example.createCriteria();
        criteria.andEqualTo("code", code);
        criteria.andEqualTo("version", version);
        PromoteActivityHistoryDomain activity = mybatisManager.selectOneActivityHistoryByExample(example);
        // 查询策略信息
        Example example1 = new Example(PromoteActivityStrategyHistoryDomain.class);
        Example.Criteria criteria1 = example1.createCriteria();
        criteria1.andEqualTo("activityCode", code);
        criteria1.andEqualTo("activityVersion", version);
        List<PromoteActivityStrategyHistoryDomain> strategyList = mybatisManager.selectStrategyHistoryByExample(example1);
        // 取白名单策略
        PromoteActivityStrategyHistoryDomain strategy = strategyList.stream().filter(item
                -> chooseStrategy(item, condition, ruleExpression, true)).findFirst().orElse(null);
        return ImmutableMap.of(ACTIVITY, JsonUtils.toJson(activity), STRATEGY, JsonUtils.toJson(strategy));
    }

    private boolean chooseStrategy(PromoteActivityStrategyHistoryDomain item,
                                   CrowdCondition condition,
                                   RuleExpression ruleExpression,
                                   boolean useNewLogic) {
        String config = useNewLogic ? item.getRuleConfig() : item.getCrowdConfig();
        String expected = useNewLogic ? JsonUtils.toJson(ruleExpression) : JsonUtils.toJson(condition);
        return StringUtils.isNotBlank(config) && config.equals(expected);
    }
}
