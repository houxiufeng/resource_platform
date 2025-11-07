package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.LocationCityDqInvoker;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.apache.dubbo.common.utils.StringUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.APP_CODE;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @Author huihui.yan
 * @Date 2024/10/29
 * @Description
 */
@Slf4j
@Task(value = "city")
@StrategyInfo(name = "用户定位城市对应素材", code = "city", desc = "用户定时城市对应素材")
public class LocationCityStrategy extends AbstractPositionStrategy {

    private static final String LOCATION_CITY_CODE = "city";

    private static final String CITY = "city";
    @Resource
    LocationCityDqInvoker locationCityDqInvoker;

    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取上下文参数
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        strategyContext.getResultInfo().setStrategy(this.getClass().getSimpleName());

        // 获取策略配置
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String city = conditionConfig.getValue1();
        //经度
        String lgt = userRequestContext.getLgt();
        //维度
        String lat = userRequestContext.getLat();
        if (StringUtils.isBlank(lgt) || StringUtils.isBlank(lat)) {
            Cparam cParam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);
            if (cParam == null || StringUtils.isBlank(cParam.getLgt()) || StringUtils.isBlank(cParam.getLat())) {
                return createFailedResult(strategyContext, String.format("userRequestContext=%s missing longitude and latitude", JsonUtils.toJson(userRequestContext)));
            }
            lgt = cParam.getLgt();
            lat = cParam.getLat();
        }

        LocationCityDqInvoker.Address location = locationCityDqInvoker.getLocation(Double.parseDouble(lgt), Double.parseDouble(lat), 1, APP_CODE, 1, APP_CODE);
        if (location == null || location.getAddressDetail() == null || StringUtils.isBlank(location.getAddressDetail().getCity())) {
            QMonitor.recordOne("query_user_location_city_is_null");
            return createFailedResult(strategyContext, String.format("lat=%s,lgt=%s user location city is null", lat, lgt));
        }
        Set<String> citySet = new HashSet<>(SPLITTER_COMMA.splitToList(city));
        if (citySet.contains(location.getAddressDetail().getCity())) {
            return createSuccessResult(strategyContext);
        }

        return createFailedResult(strategyContext, String.format("lat=%s,lgt=%s city=%s unmatched", lat, lgt, location.getAddressDetail().getCity()));
    }


    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{CITY};
    }


    @Override
    public String checkMngParam(List<CrowdCondition> crowdConditionList) {

        Map<String, CrowdCondition> conditionMap = crowdConditionList.stream().collect(Collectors.toMap(CrowdCondition::getConfigKey, crowdCondition -> crowdCondition));
        if (MapUtils.isEmpty(conditionMap)) {
            return null;
        }

        CrowdCondition businessTypeCondition = conditionMap.get(CITY);
        if (businessTypeCondition == null || businessTypeCondition.getValue() == null) {
            return "code:" + LOCATION_CITY_CODE + " configKey:" + CITY + " 值不能为空";
        }

        return null;
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        List<CrowdCondition> crowdConditions = new ArrayList<>();
        // 标签编码
        CrowdCondition tagCodeCondition = new CrowdCondition();
        tagCodeCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        tagCodeCondition.setCode(LOCATION_CITY_CODE);
        tagCodeCondition.setName("定位城市");
        tagCodeCondition.setConfigKey(CITY);
        crowdConditions.add(tagCodeCondition);

        return crowdConditions;
    }

}
