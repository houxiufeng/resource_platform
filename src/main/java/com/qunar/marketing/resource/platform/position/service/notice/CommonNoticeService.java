package com.qunar.marketing.resource.platform.position.service.notice;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.List;

import static com.qunar.marketing.resource.platform.position.service.materialDashboard.MaterialDashBoardServiceImpl.activityVersionDetailContentId;
import static com.qunar.marketing.resource.platform.position.service.materialDashboard.MaterialDashBoardServiceImpl.resourcePlatformMofangUri;

/**
 * 通用消息通知
 *
 * @author xiaokai.lin
 * @date 2024/9/24 13:54
 */
@Slf4j
@Service
public class CommonNoticeService extends NoticeBaseService {

    @Resource
    private MybatisManager mybatisManager;

    @QMapConfig(value = "materialDashboard.properties", key = "environment", defaultValue = "beta环境")
    public static String environment;

    private static final String TEMPLATE = "【资源位活动%s】- %s\n" +
            "资源位code：%s\n" +
            "活动名：%s\n" +
            "活动code：%s\n" +
            "操作人：%s\n" +
            "新版本号：%s\n" +
            "活动链接：%s\n" +
            "旧版本号：%s\n" +
            "活动链接：%s";

    private static final String OFFLINE_TEMPLATE = "【资源位活动%s】- %s\n" +
            "资源位code：%s\n" +
            "活动名：%s\n" +
            "活动code：%s\n" +
            "操作人：%s\n" +
            "版本号：%s\n" +
            "活动链接：%s\n";

    @Override
    public String buildContent(PromoteActivityHistoryDomain activity, PromoteActivityStrategyHistoryDomain strategy, String action) {
        // 获取参数
        String code = activity.getCode();
        String name = activity.getName();
        String creator = activity.getLastModifier();
        Integer version = activity.getVersion();
        String resourceCode = activity.getResourceCode();
        // 查上一版本号
        List<Integer> versions = mybatisManager.queryRecentVersion(code, 2);
        if (CollectionUtils.isEmpty(versions)) {
            log.error("build_notice_detail_query_version_error, code:{}", code);
            QMonitor.recordOne("build_notice_detail_query_version_error");
            return null;
        }
        // 下线/首次上线
        String jumpUrl = String.format(JUMP_URL, resourcePlatformMofangUri, activityVersionDetailContentId, code, version, resourceCode);
        if (versions.size() == 1) {
            return String.format(OFFLINE_TEMPLATE, action, environment, resourceCode, name, code, creator, version, jumpUrl);
        }
        // 构建通知内容
        Integer preVersion = versions.stream().filter(v -> !v.equals(version)).findFirst().orElse(null);
        String preJumpUrl = String.format(JUMP_URL, resourcePlatformMofangUri, activityVersionDetailContentId, code, preVersion, resourceCode);
        return String.format(TEMPLATE, action, environment, resourceCode, name, code, creator, version, jumpUrl, preVersion, preJumpUrl);
    }
}
