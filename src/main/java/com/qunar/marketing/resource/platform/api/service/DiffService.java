package com.qunar.marketing.resource.platform.api.service;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.util.JsonDiffUtils;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * @author yunhe.wei
 */
@Service
@Slf4j
public class DiffService<T extends ContentCommonConfigVo> {

    @Resource
    private ResourcePositionApiService resourcePositionApiService;

    @Resource(name = "positionDiffExecutor")
    private ExecutorService positionDiffExecutor;

    @QMapConfig(value = "resource.properties", key = "resource_pos_diff_switch_map", defaultValue = "oldResourceApplet:true;newResourceApplet:false;diffResourceApplet:false;oldDoAppDelivery:true;newDoAppDelivery:false;diffDoAppDelivery:false;oldResourceApp:true;newResourceApp:false;diffResourceApp:false;")
    public static Map<String, Boolean> switchMap;

    @QMapConfig(value = "resource.properties", key = "resource_pos_diff_switch_set", defaultValue = "")
    public static Set<String> switchSet;

    @QMapConfig(value = "resource.properties", key = "resource_pos_diff_black_pos_code", defaultValue = "")
    public static Set<String> blackPosCodeSet;


    /**
     * 资源位diff
     *
     * @param reqParam   请求参数
     * @param oldResult  老资源位结果
     * @param monitor    监控
     * @param diffSwitch diff开关
     */
    public void diffResourcePosition(UserRequestContext reqParam, Object oldResult, String monitor, Boolean diffSwitch) {
        if (Objects.isNull(diffSwitch) || !diffSwitch) {
            return;
        }
        if (blackPosCodeSet.contains(reqParam.getResourcePosCode())) {
            return;
        }
        try {
            CompletableFuture.runAsync(() -> {
                Object newResult = null;
                try {
                    newResult = resourcePositionApiService.getResourceResult(reqParam);
                } catch (ServiceException e) {
                    log.info("resource_api_service_error, un={}, identifier={}, posCode={}", reqParam.getUserName(), reqParam.getUserIdentifierId(), reqParam.getResourcePosCode(), e);
                    QMonitor.recordOne("resource_api_service_error", ImmutableMap.of("posCode", reqParam.getResourcePosCode()));
                }
                boolean oldTrue = Objects.nonNull(oldResult);
                boolean newTrue = Objects.nonNull(newResult);
                QMonitor.recordOne(monitor + "_result_" + oldTrue + "_" + newTrue, ImmutableMap.of("posCode", reqParam.getResourcePosCode()));
                if (oldTrue && newTrue) {
                    Pair<Boolean, String> diff = JsonDiffUtils.diff(oldResult, newResult);
                    QMonitor.recordOne(monitor + "_diff_" + diff.getLeft(), ImmutableMap.of("posCode", reqParam.getResourcePosCode()));
                    if (!diff.getLeft()) {
                        log.info(monitor + "[diff存在差异V1], posCode={}, un={}, identifier={}, gap={}, oldResult={}, newResult={}", reqParam.getResourcePosCode(), reqParam.getUserName(), reqParam.getUserIdentifierId(), diff.getRight(), JsonUtils.toJson(oldResult), JsonUtils.toJson(newResult));
                    }
                }
                if (oldTrue != newTrue) {
                    log.info(monitor + "[diff存在差异V2], posCode={}, un={}, identifier={}, oldResult={}, newResult={}", reqParam.getResourcePosCode(), reqParam.getUserName(), reqParam.getUserIdentifierId(), JsonUtils.toJson(oldResult), JsonUtils.toJson(newResult));
                }
            }, positionDiffExecutor);
        } catch (Exception e) {
            log.error("diff_resource_position_error, reqParam={}, oldResult={}", JsonUtils.toJson(reqParam), JsonUtils.toJson(oldResult), e);
            QMonitor.recordOne("diff_resource_position_error", ImmutableMap.of("posCode", reqParam.getResourcePosCode()));
        } finally {
            QMonitor.recordOne("diff_resource_position", ImmutableMap.of("posCode", reqParam.getResourcePosCode()));
        }
    }


}
