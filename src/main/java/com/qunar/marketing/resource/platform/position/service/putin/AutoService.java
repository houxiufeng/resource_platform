package com.qunar.marketing.resource.platform.position.service.putin;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.MoFangUser;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.model.dto.ActivityStatusChangeDto;
import com.qunar.marketing.resource.platform.position.model.dto.UpdateStatusDto;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import qunar.tc.qmq.Message;
import qunar.tc.qmq.MessageProducer;

import javax.annotation.Resource;

/**
 * @author yunhe.wei
 */
@Service
@Slf4j
public class AutoService extends PutInService {
    @Resource
    private MybatisManager mybatisManager;

    @Resource
    private MessageProducer producer;

    @Resource
    private ActivityService activityService;


    @Value("${mkt.user.resource.platform.activity.auto.online}")
    private String subject;

    public boolean updateStatus(PromoteActivityHistoryDomain promoteActivityHistoryDomain, ActivityStatusEnum activityStatus) {
        try {
            PromoteActivityHistoryDomain build = PromoteActivityHistoryDomain.builder().status(activityStatus.getCode()).id(promoteActivityHistoryDomain.getId()).build();
            int update = mybatisManager.updateByPrimaryKeySelective(build);
            if (update < 1) {
                QMonitor.recordOne("auto_placement_status_fail");
                return false;
            }

            UpdateStatusDto updateStatusDto = new UpdateStatusDto();
            updateStatusDto.setCode(promoteActivityHistoryDomain.getCode());
            updateStatusDto.setVersion(promoteActivityHistoryDomain.getVersion());
            updateStatusDto.setTargetActivityStatusEnum(ActivityStatusEnum.GRAY);
            MoFangUser moFangUser = MoFangUser.builder().userId(promoteActivityHistoryDomain.getLastModifier()).build();
            Boolean aBoolean = activityService.updateStatusLock(updateStatusDto, moFangUser);

            if (!aBoolean) {
                QMonitor.recordOne("auto_placement_gray_fail");
                return false;
            }

            ActivityStatusChangeDto activityStatusChangeDto = new ActivityStatusChangeDto();
            activityStatusChangeDto.setCode(promoteActivityHistoryDomain.getCode());
            activityStatusChangeDto.setVersion(promoteActivityHistoryDomain.getVersion());
            activityStatusChangeDto.setUpdateReason("自动化投放上线");
            //更新数据库
            Boolean updateDb = activityService.activityOnlineWrapper(activityStatusChangeDto, moFangUser);
            if (!updateDb) {
                QMonitor.recordOne("auto_placement_online_db_fail");
                return false;
            }
            //更新缓存
            activityService.updateActivityAllCache(activityStatusChangeDto.getCode(), activityStatusChangeDto.getVersion());
            // 发送消息告知推送者

            sendOnlinMessage(promoteActivityHistoryDomain, true);


            return true;
        } catch (Exception e) {
            log.error("自动化投放上线失败 promoteActivityHistoryDomain:{},activityStatus:{}", JsonUtils.toJson(promoteActivityHistoryDomain), activityStatus, e);
            QMonitor.recordOne("auto_placement_online_fail");
            sendOnlinMessage(promoteActivityHistoryDomain, false);
        }
        return false;

    }

    private void sendOnlinMessage(PromoteActivityHistoryDomain promoteActivityHistoryDomain, boolean online) {
        Message message = producer.generateMessage(subject);

        message.setProperty("resourceCode", promoteActivityHistoryDomain.getResourceCode());
        message.setProperty("activityCode", promoteActivityHistoryDomain.getCode());
        message.setProperty("online", online);

        log.info("发送活动上线消息告知自动投放者 message:{}", JsonUtils.toJson(message));
        producer.sendMessage(message);
        QMonitor.recordOne("auto_placement_online_message");
    }
}
