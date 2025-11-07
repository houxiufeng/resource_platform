package com.qunar.marketing.resource.platform.position.service.status;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.position.model.UpdateStatusParam;

/**
 * 修改状态太
 *
 * @author yunhe.wei
 */
public interface StatusUpdateService {

    Boolean updateStatus(UpdateStatusParam updateStatusParam) throws ServiceException;
}
