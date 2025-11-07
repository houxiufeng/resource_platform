package com.qunar.marketing.resource.platform.position.service.notice;

import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.invoker.FeiShuInvoker;
import com.qunar.marketing.resource.platform.common.invoker.NocInvoker;
import com.qunar.marketing.resource.platform.common.invoker.QTalkInvoker;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityEventEnum;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

import static com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig.fsSwitch;
import static com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig.qtSwitch;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SEMICOLON_SPLITTER;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;
import static com.qunar.marketing.resource.platform.position.event.NocEventListener.fsGroupIds;
import static com.qunar.marketing.resource.platform.position.event.NocEventListener.groupchatIds;

/**
 * 通知基础流程
 *
 * @author xiaokai.lin
 * @date 2024/9/24 13:55
 */
@Slf4j
public abstract class NoticeBaseService {

    @Resource
    private NocInvoker nocInvoker;

    @Resource
    private QTalkInvoker qTalkInvoker;

    @Resource
    private FeiShuInvoker feiShuInvoker;

    @Resource(name = "commonExecutor")
    private ExecutorService commonExecutor;

    @Resource
    private MybatisManager mybatisManager;

    public static final String JUMP_URL = "%s?contentId=%s&rockMenuKey=marketingDeployment&type=upgrade&source=history&activityCode=%s&version=%s&resourceCode=%s";

    /**
     * 消息通知
     *
     * @param activity      活动信息
     * @param strategy      策略信息
     * @param activityEvent 操作行为
     */
    public void notice(PromoteActivityHistoryDomain activity, PromoteActivityStrategyHistoryDomain strategy, ActivityEventEnum activityEvent) {
        String code = activity.getCode();
        Integer version = activity.getVersion();
        String action = activityEvent.getDesc();
        try {
            // 从数据库查出该历史版本记录
            PromoteActivityHistoryDomain historyDomain = mybatisManager.selectPromoteActivityHistoryDomainByCode(code, version);
            // 取通知人qt名
            Example example = new Example(PromoteActivityDomain.class);
            Example.Criteria criteria = example.createCriteria();
            criteria.andEqualTo("code", code);
            criteria.andEqualTo("resourceCode", activity.getResourceCode());
            PromoteActivityDomain promoteActivityDomain = mybatisManager.selectOneActivityByExample(example);
            String responsiblePerson = promoteActivityDomain.getResponsiblePerson();
            historyDomain.setResponsiblePerson(responsiblePerson);
            historyDomain.setName(promoteActivityDomain.getName());
            // 构建通知内容
            String content = buildContent(historyDomain, strategy, action);
            if (StringUtils.isBlank(content)) {
                log.error("build_notice_content_blank, code:{}, version:{}", code, version);
                QMonitor.recordOne("build_notice_content_blank");
                return;
            }
            // 设通知人qt名
            Set<String> responsiblerSet = new HashSet<>(SPLITTER_COMMA.splitToList(responsiblePerson));
            // 加上默认的通知人
            responsiblerSet.addAll(SEMICOLON_SPLITTER.splitToList(ResourcePositionService.defaultResponsible));
            // 异步通知消息
            log.info("noc_event_listener, action:{}, code:{}, version:{}", action, code, version);
            if (activityEvent.isNoc()) {
                CompletableFuture.runAsync(() -> nocInvoker.sendToNoc(content, content), commonExecutor);
            }
            // 发送qt消息
            if (activityEvent.isQTalk()) {
                if (qtSwitch) {
                    CompletableFuture.runAsync(() -> qTalkInvoker.sendQTalkToPerson(Lists.newArrayList(responsiblerSet), content), commonExecutor);
                    CompletableFuture.runAsync(() -> qTalkInvoker.sendQTalkToGroup(groupchatIds, content), commonExecutor);
                }
                if (fsSwitch) {
                    CompletableFuture.runAsync(() -> feiShuInvoker.sendFsToPerson(responsiblerSet, content), commonExecutor);
                    CompletableFuture.runAsync(() -> feiShuInvoker.sendFsToGroup(fsGroupIds, content), commonExecutor);
                }
            }
        } catch (Exception e) {
            log.error("notice_base_error, code:{}, version:{}", code, version, e);
            QMonitor.recordOne("notice_base_error");
        }
    }

    ;

    /**
     * 构建通知内容
     *
     * @param activity 活动信息
     * @param strategy 策略信息
     * @param action   操作行为
     */
    public abstract String buildContent(PromoteActivityHistoryDomain activity, PromoteActivityStrategyHistoryDomain strategy, String action);

}
