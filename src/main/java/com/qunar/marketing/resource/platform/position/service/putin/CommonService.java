package com.qunar.marketing.resource.platform.position.service.putin;

import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * @author yunhe.wei
 */
@Service
public class CommonService extends PutInService{

    @Resource
    private MybatisManager mybatisManager;
    @Override
    public boolean updateStatus(PromoteActivityHistoryDomain promoteActivityHistoryDomain, ActivityStatusEnum activityStatus) {
        PromoteActivityHistoryDomain build = PromoteActivityHistoryDomain.builder().status(activityStatus.getCode()).id(promoteActivityHistoryDomain.getId()).build();
        int update = mybatisManager.updateByPrimaryKeySelective(build);

        return update > 0;
    }
}
