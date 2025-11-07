package com.qunar.marketing.resource.platform.position.config;

import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.position.enums.ServiceTypeEnum;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QTableConfig;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Component
public class RemoteServiceConfig {

    private static List<RemoteServiceInfo> remoteServiceInfos = Lists.newArrayList();

    @QTableConfig("remote_service_config.t")
    private void onChange(List<RemoteServiceInfo> remoteServiceInfoList) throws ServiceException {
        try {
            this.remoteServiceInfos = remoteServiceInfoList;
        } catch (Exception e) {
            log.error("load_remote_service_config_error", e);
            QMonitor.recordOne("load_remote_service_config_error");
            throw new ServiceException(ErrorEnum.REMOTE_SERVICE_CONFIG_ERROR.getCode(), ErrorEnum.REMOTE_SERVICE_CONFIG_ERROR.getMessage());
        }

    }


    public static List<RemoteServiceInfo> findRemoteServiceInfos(String resPosCode, String activityCode) {
        return remoteServiceInfos.stream().filter(remoteServiceInfo -> {
            if (!Objects.equals(resPosCode, remoteServiceInfo.getResPosCode())) {
                return false;
            }
            if (StringUtils.isNotBlank(activityCode)) {
                return Objects.equals(activityCode, remoteServiceInfo.getActivityCode());
            }
            return true;

        }).collect(Collectors.toList());
    }

    public static RemoteServiceInfo findRemoteServiceInfo(String resPosCode, String activityCode) {
        return findRemoteServiceInfos(resPosCode, activityCode).stream().findFirst().orElse(null);
    }

    public static RemoteServiceInfo findRemoteServiceInfo(String resPosCode, String activityCode, String serviceName) {
        return remoteServiceInfos.stream().filter(remoteServiceInfo -> Objects.equals(resPosCode, remoteServiceInfo.getResPosCode())
                        && Objects.equals(activityCode, remoteServiceInfo.getActivityCode())
                        && Objects.equals(serviceName, remoteServiceInfo.getServiceName()))
                .findFirst().orElse(null);
    }

}
