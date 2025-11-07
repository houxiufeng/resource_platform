package com.qunar.marketing.resource.platform.position.schedule;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Multimap;
import com.qunar.marketing.resource.platform.common.invoker.EmployeeInfoInvoker;
import com.qunar.marketing.resource.platform.common.invoker.FeiShuInvoker;
import com.qunar.marketing.resource.platform.common.invoker.QTalkInvoker;
import com.qunar.marketing.resource.platform.common.model.EmployeeInfoResp;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.tc.qschedule.config.QSchedule;
import qunar.tc.schedule.Parameter;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig.fsSwitch;
import static com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig.qtSwitch;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SEMICOLON_SPLITTER;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * 检查活动负责人是否离职，如果离职就发提醒
 */
@Slf4j
@Component
public class EmployeeStatusChecker {

    @Autowired
    private ActivityService activityService;
    @Resource
    private EmployeeInfoInvoker employeeInfoInvoker;
    @Resource
    private QTalkInvoker qTalkInvoker;
    @Resource
    private FeiShuInvoker feiShuInvoker;
    @Resource(name = "commonExecutor")
    private ExecutorService commonExecutor;

    private static final String TITLE = "【活动负责人[%s]离职，请及时修改负责人信息】\n";
    private static final String LINK = "http://mofang.corp.qunar.com/rock/frame/22170?contentId=%s&rockMenuKey=marketingDeployment&resourceCode=%s";
    @QMapConfig(value = "resource.properties", key = "resource_position_contentId", defaultValue = "24376")
    private String contentId;



    private static final String ITEM =  "资源位code：%s\n" +
            "活动名：%s\n" +
            "活动code：%s\n" +
            "负责人：%s\n" +
            "资源位链接：%s\n\n";

    @QSchedule("mkt.resource.platform.activity.responsible.status.check")
    public void run(Parameter parameter) throws Exception {
        long start = System.currentTimeMillis();
        log.info("activity responsible status check start");
        List<PromoteActivityHistoryDomain> activityHistories = activityService.getAvailablePromoteActivityHistoryDomains();
        Set<String> activityCodes = activityHistories.stream().map(PromoteActivityHistoryDomain::getCode).collect(Collectors.toSet());
        List<PromoteActivityDomain> activities = activityService.selectActivityListByCodes(activityCodes);

        //{"san.zhang": ["activity1", "activity2"], "si.li": ["activity3"]}
        Multimap<String, PromoteActivityDomain> multimap = ArrayListMultimap.create();
        for (PromoteActivityDomain activity : activities) {
            String responsiblePerson = activity.getResponsiblePerson();
            List<String> responsiblePersons = SPLITTER_COMMA.splitToList(responsiblePerson);
            for (String person : responsiblePersons) {
                multimap.put(person, activity);
            }
        }

        // 默认的通知人
        Set<String> responsiblerSet = new HashSet<>(SEMICOLON_SPLITTER.splitToList(ResourcePositionService.defaultResponsible));
        //检查是否离职
        for (String person : multimap.keySet()) {
            EmployeeInfoResp.EmplInfo employeeInfo = employeeInfoInvoker.getEmployeeInfo(person);
            if (employeeInfo == null || !EmployeeInfoResp.EmplInfo.QUIT.equals(employeeInfo.getHrStatus())) {
                continue;
            }
            // 发送提醒
            responsiblerSet.add(employeeInfo.getSupervisorRtxAccount());
            String title = String.format(TITLE, person);
            StringBuffer detail = new StringBuffer();
            for (PromoteActivityDomain activity : multimap.get(person)) {
                detail.append(String.format(ITEM, activity.getResourceCode(), activity.getName(), activity.getCode(), activity.getResponsiblePerson(), String.format(LINK, contentId, activity.getResourceCode())));
            }
            if (qtSwitch) {
                CompletableFuture.runAsync(() -> qTalkInvoker.sendQTalkToPerson(Lists.newArrayList(responsiblerSet), title + detail), commonExecutor);
            }
            if (fsSwitch) {
                CompletableFuture.runAsync(() -> feiShuInvoker.sendFsToPerson(responsiblerSet, title + detail), commonExecutor);
            }
        }
        log.info("activity responsible status check end, used {} ms", System.currentTimeMillis() - start);
    }

}
