package com.qunar.marketing.resource.platform.position.service.putin;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.enums.PositionStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

import static com.qunar.marketing.resource.platform.position.service.ResourcePositionService.getPosCacheKey;

/**
 * 资源位审核修改状态
 * @author xiaokai.lin
 * @date 2024/9/6 16:44
 */
@Slf4j
@Service
public class ResourceService extends PutInService {

    @Resource
    private RedisManager redisManager;

    @Resource
    private MybatisManager mybatisManager;

    public boolean updateResourceStatus(ResourcePositionDomain position, ActivityStatusEnum activityStatus) {
        // 审核通过逻辑删除
        if (activityStatus.equals(ActivityStatusEnum.SUCCESS)) {
            return handleAuditSuccess(position);
        }
        // 其他状态恢复正常
        position.setStatus(PositionStatusEnum.NORMAL.getCode());
        return mybatisManager.updateByPrimaryKey(position) > 0;
    }

    private boolean handleAuditSuccess(ResourcePositionDomain position) {
        // 修改资源位状态
        position.setStatus(PositionStatusEnum.DELETED.getCode());
        int update = mybatisManager.updateByPrimaryKey(position);
        if (update == 0) {
            log.error("update_resource_status_db_error, code:{}", position.getCode());
            QMonitor.recordOne("update_resource_status_db_error");
            return false;
        }
        // 删除资源位缓存
        Long del = redisManager.del(getPosCacheKey(position.getCode()));
        if (del == 0) {
            log.error("update_resource_status_error_error, code:{}", position.getCode());
            QMonitor.recordOne("update_resource_status_error_error");
            return false;
        }
        return true;
    }
}
