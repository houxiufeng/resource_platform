package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.LocationCityDqInvoker;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.utils.StringUtils;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.Set;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.APP_CODE;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @Author huihui.yan
 * @Date 2024/10/29
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.LOCATION_CITY_RULE)
@StrategyInfo(name = "用户定位城市对应素材", code = RuleConstant.LOCATION_CITY_RULE, desc = "用户定时城市对应素材")
public class LocationCityRuleStrategy extends AbstractRuleStrategy {

    @Resource
    LocationCityDqInvoker locationCityDqInvoker;

    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) {
        // 获取上下文参数
        UserRequestContext userRequestContext = ruleContext.getReqContext();
        ruleContext.getResourceContext().setStrategy(this.getClass().getSimpleName());

        String city = CommonUtils.getConfigParam(ruleConfig, RuleConstant.CITY);
        //经度
        String lgt = userRequestContext.getLgt();
        //维度
        String lat = userRequestContext.getLat();
        if (StringUtils.isBlank(lgt) || StringUtils.isBlank(lat)) {
            Cparam cParam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);
            if (cParam == null || StringUtils.isBlank(cParam.getLgt()) || StringUtils.isBlank(cParam.getLat())) {
                return failResult(FailReasonEnum.MISSING_LGT_LAT);
            }
            lgt = cParam.getLgt();
            lat = cParam.getLat();
        }

        LocationCityDqInvoker.Address location = locationCityDqInvoker.getLocation(Double.parseDouble(lgt), Double.parseDouble(lat), 1, APP_CODE, 1, APP_CODE);
        if (location == null || location.getAddressDetail() == null || StringUtils.isBlank(location.getAddressDetail().getCity())) {
            QMonitor.recordOne("query_user_location_city_is_null");
            return failResult(FailReasonEnum.CITY_GET_NULL);
        }
        Set<String> citySet = new HashSet<>(SPLITTER_COMMA.splitToList(city));
        if (citySet.contains(location.getAddressDetail().getCity())) {
            return successResult();
        }
        return failResult(FailReasonEnum.LOCATION_CITY_MISSED);
    }


}
