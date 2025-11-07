package com.qunar.marketing.resource.platform.position.service.notice;

import com.qunar.market.util.JodaTimeUtils;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.schedule.ActivityExpireNoticeChecker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;

import static com.qunar.marketing.resource.platform.position.service.materialDashboard.MaterialDashBoardServiceImpl.activityVersionDetailContentId;
import static com.qunar.marketing.resource.platform.position.service.materialDashboard.MaterialDashBoardServiceImpl.resourcePlatformMofangUri;

/**
 * 策略过期消息通知
 * @author xiaokai.lin
 * @date 2024/9/25 11:24
 */
@Slf4j
@Service
public class StrategyExpireNoticeService extends NoticeBaseService {

    @Resource
    private ActivityExpireNoticeChecker activityExpireNoticeChecker;

    private static final String TEMPLATE = "【策略到期提醒】\n" +
            "资源位code：%s\n" +
            "活动名：%s\n" +
            "活动code：%s\n" +
            "策略id：%s\n" +
            "下线时间：%s\n" +
            "负责人：%s\n" +
            "资源位链接：%s\n" +
            "还有%s天到期，请注意调整策略！！！";

    @Override
    public String buildContent(PromoteActivityHistoryDomain activity, PromoteActivityStrategyHistoryDomain strategy, String action) {
        // 获取参数
        String code = activity.getCode();
        String name = activity.getName();
        Integer version = activity.getVersion();
        String resourceCode = activity.getResourceCode();
        String persons = activity.getResponsiblePerson();
        // 构建文案
        Date endDate = activityExpireNoticeChecker.getRangeMaxEndDate(strategy);
        Integer diff = JodaTimeUtils.diffDay(new Date(), endDate);
        String endTimeFormat = JodaTimeUtils.format(endDate, JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS);
        String jumpUrl = String.format(JUMP_URL, resourcePlatformMofangUri, activityVersionDetailContentId, code, version, resourceCode);
        return String.format(TEMPLATE, resourceCode, name, code, strategy.getId(), endTimeFormat, persons, jumpUrl, diff);
    }
}
