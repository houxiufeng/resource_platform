package com.qunar.marketing.resource.platform.position.service.status;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.model.UpdateStatusParam;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class DeleteServiceImpl implements StatusUpdateService {
    @Resource
    private MybatisManager mybatisManager;
    @Autowired
    private ResourcePositionService resourcePositionService;


    @Override
    public Boolean updateStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        PromoteActivityHistoryDomain activityHistoryDomain = updateStatusParam.getPromoteActivityHistoryDomain();
        //只有草稿状态，审批拒绝状态的才可以删除
        if (!(ActivityStatusEnum.DRAFT.getCode().equals(activityHistoryDomain.getStatus())
                || ActivityStatusEnum.REJECTED.getCode().equals(activityHistoryDomain.getStatus()))) {
            throw new ServiceException(ErrorEnum.ACTIVITY_HISTORY_CAN_NOT_DELETE.getCode(), ErrorEnum.ACTIVITY_HISTORY_CAN_NOT_DELETE.getMessage());
        }

        List<String> responsibleList = Optional.ofNullable(resourcePositionService.getDefaultResponsible())
                .map(s -> Arrays.stream(s.split(";")))
                .orElseGet(Stream::empty)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        responsibleList.add(activityHistoryDomain.getCreator());
        if (!responsibleList.contains(updateStatusParam.getMoFangUser().getUserId())) {
            throw new ServiceException(ErrorEnum.USER_NOT_PERMIT.getCode(), ErrorEnum.USER_NOT_PERMIT.getMessage());
        }

        PromoteActivityHistoryDomain targetDomain = PromoteActivityHistoryDomain.builder()
                .id(activityHistoryDomain.getId())
                .status(ActivityStatusEnum.DELETED.getCode())
                .updateTime(new Date())
                .lastModifier(updateStatusParam.getMoFangUser().getUserId())
                .build();
        return mybatisManager.updateByPrimaryKeySelective(targetDomain) > 0;

    }
}
