package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.SmartUvDqInvoker;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.model.dto.TaggerDataDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @author leileil.zhang
 */
@Slf4j
@Task(value = RuleConstant.SMART_UV_RULE)
@StrategyInfo(name = "智能UV策略", code = RuleConstant.SMART_UV_RULE, desc = "智能UV策略")
public class SmartUvRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private SmartUvDqInvoker smartUvDqInvoker;

    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) {
        String userName = ruleContext.getReqContext().getUserName();
        String travelScene = CommonUtils.getConfigParam(ruleConfig, RuleConstant.SMART_UV_TRAVEL_SCENE);
        String intentionBiz = CommonUtils.getConfigParam(ruleConfig, RuleConstant.SMART_UV_INTENTION_BIZ);
        String requirementPhase = CommonUtils.getConfigParam(ruleConfig, RuleConstant.SMART_UV_REQUIREMENT_PHASE);
        if (StringUtils.isAnyBlank(travelScene, intentionBiz, requirementPhase)) {
            log.info("SmartUvRuleStrategy param missing, travelScene={}, intentionBiz={}, requirementPhase={}", travelScene, intentionBiz, requirementPhase);
            return failResult(FailReasonEnum.PARAM_MISSING);
        }
        //查询用户uv数据
        TaggerDataDto taggerDataDto = smartUvDqInvoker.queryTaggerData(userName);
        if (Objects.isNull(taggerDataDto)) {
            log.info("SmartUvRuleStrategy_not_pass_taggerDataDto_is_null, userName={}", userName);
            return failResult(FailReasonEnum.CHECK_NO_PASS);
        }
        boolean travelSceneMatch = isTravelSceneMatch(taggerDataDto, travelScene);
        boolean intentionBizMatch = isIntentionBizMatch(taggerDataDto, intentionBiz);
        boolean isRequirementPhase = isRequirementPhaseMatch(taggerDataDto, requirementPhase);
        if (!travelSceneMatch || !intentionBizMatch || !isRequirementPhase) {
            QMonitor.recordOne("smartUvRuleStrategy_not_pass");
            log.info("SmartUvRuleStrategy_not_pass, userName={} taggerDataDto={}", userName, JsonUtils.toJson(taggerDataDto));
            return failResult(FailReasonEnum.CHECK_NO_PASS);
        }

        return successResult();
    }

    private boolean isRequirementPhaseMatch(TaggerDataDto taggerDataDto, String requirementPhase) {
        List<String> requirementPhaseList = SPLITTER_COMMA.splitToList(requirementPhase).stream().distinct().collect(Collectors.toList());
        if (requirementPhaseList.contains(CommonConstant.ALL)) {
            return true;
        }
        List<String> userRequirementPhase = taggerDataDto.getRequirementPhase();
        if (CollectionUtils.isEmpty(userRequirementPhase)) {
            return false;
        }
        for (String phase : requirementPhaseList) {
            if (userRequirementPhase.contains(phase)) {
                return true;
            }
        }
        return false;

    }

    private boolean isIntentionBizMatch(TaggerDataDto taggerDataDto, String intentionBiz) {
        //只要用户输入了所有，就认为符合
        List<String> intentionBizList = SPLITTER_COMMA.splitToList(intentionBiz).stream().distinct().collect(Collectors.toList());
        if (intentionBizList.contains(CommonConstant.ALL)) {
            return true;
        }
        List<TaggerDataDto.IntentBusiness> userIntentBusinessList = taggerDataDto.getIntentBusiness();
        if (CollectionUtils.isEmpty(userIntentBusinessList)) {
            return false;
        }
        List<String> userHitbizList = userIntentBusinessList.stream()
                .map(TaggerDataDto.IntentBusiness::getBiz)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(userHitbizList)) {
            return false;
        }
        for (String biz : intentionBizList) {
            if (userHitbizList.contains(biz)) {
                return true;
            }
        }
        return false;
    }

    private boolean isTravelSceneMatch(TaggerDataDto taggerDataDto, String travelScene) {
       /* //只要用户输入了所有，就认为符合
        List<String> travelSceneList = SPLITTER_COMMA.splitToList(travelScene).stream().distinct().collect(Collectors.toList());
        if (travelSceneList.contains(CommonConstant.ALL)) {
            return true;
        }
        TaggerDataDto.Scene userSceneList = taggerDataDto.getScene();
        if (CollectionUtils.isEmpty(userSceneList)) {
            return false;
        }
        List<String> userHitScene = userSceneList.stream()
                .filter(it -> CollectionUtils.isNotEmpty(it.getUserTypes()))
                .flatMap(it -> it.getUserTypes().stream().filter(StringUtils::isNotBlank))
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(userHitScene)) {
            return false;
        }
        for (String scene : travelSceneList) {
            if (userHitScene.contains(scene)) {
                return true;
            }
        }
        return false;*/
        return true;
    }

}
