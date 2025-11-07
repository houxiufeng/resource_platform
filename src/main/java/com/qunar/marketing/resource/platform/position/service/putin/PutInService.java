package com.qunar.marketing.resource.platform.position.service.putin;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;

/**
 * @author yunhe.wei
 */
public abstract class PutInService {

    public boolean updateStatus(PromoteActivityHistoryDomain promoteActivityHistoryDomain, ActivityStatusEnum activityStatus) {
        return false;
    }

    public boolean updateResourceStatus(ResourcePositionDomain position, ActivityStatusEnum activityStatus) {
        return false;
    }
}
