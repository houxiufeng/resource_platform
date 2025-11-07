package com.qunar.marketing.resource.platform.position.service.status;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.position.model.UpdateStatusParam;
import org.springframework.stereotype.Service;

/**
 * 目标是下线状态
 * @author yunhe.wei
 */
@Service
public class OfflineServiceImpl implements StatusUpdateService {


    @Override
    public Boolean updateStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        throw new ServiceException(ErrorEnum.CAN_NOT_OFFLINE.getCode(), ErrorEnum.CAN_NOT_OFFLINE.getMessage());
    }
}
