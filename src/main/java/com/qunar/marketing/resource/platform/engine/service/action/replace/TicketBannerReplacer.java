package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.TicketBannerDqInvoker;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.demo.ConditionModel;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * @Description 门票Banner 替换
 */
@Slf4j
@Service("TicketBannerReplacer")
public class TicketBannerReplacer extends AbstractReplacer {

    @Resource
    private TicketBannerDqInvoker ticketBannerDqInvoker;


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        try {
            ActionContext actionContext = replaceRequest.getActionContext();
            UserRequestContext reqContext = actionContext.getReqContext();

            Map<String, ConditionModel> replaceConfigMap = actionContext.getActionContent().stream().collect(Collectors.toMap(ConditionModel::getConfigKey, v -> v, (k1, k2) -> k1));
            String bizLine = Optional.ofNullable(replaceConfigMap.get(ActionConstant.BIZ_LINE)).map(ConditionModel::getValue).orElse(null);
            String bizType = Optional.ofNullable(replaceConfigMap.get(ActionConstant.BIZ_TYPE)).map(ConditionModel::getValue).orElse(null);

            if (StringUtils.isAnyBlank(bizLine, bizType)) {
                log.info("TicketBannerReplacer_param_invalid, bizLine={}, bizType={}", bizLine, bizType);
                QMonitor.recordOne("TicketBannerReplacer_param_invalid");
                return fieldResultMap;
            }
            String bannerImg = ticketBannerDqInvoker.queryBannerImg(reqContext.getUserName(), reqContext.getDeparture(), reqContext.getArrival(), bizLine, bizType);
            if (StringUtils.isNotBlank(bannerImg)) {
                replaceRequest.getFieldList().forEach(field -> {fieldResultMap.put(field, bannerImg);});
            }
        } catch (Exception e) {
            log.error("train_banner_advert_replace_error, request:", e);
            QMonitor.recordOne("train_banner_advert_replace_error");
        }
        return fieldResultMap;
    }


}
