package com.qunar.marketing.resource.platform.engine.service.rule.userTagger;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Sets;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.model.dto.TaggerDataDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Objects;
import java.util.Set;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @author junshen.wang
 */
@Slf4j
@Task(value = RuleConstant.USER_TAGGER_SCENE)
@StrategyInfo(name = "出行场景策略", code = RuleConstant.USER_TAGGER_SCENE, desc = "出行场景策略")
public class SceneRuleStrategy extends UserTaggerStrategy {

    @Override
    boolean checkParam(RuleContext ruleContext, RuleConfig ruleConfig) {
        String configType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_SCENE_TYPE);
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_SCENE_VAL);
        return StringUtils.isNotBlank(configType) && StringUtils.isNotBlank(configVal);
    }

    @Override
    Pair<Boolean, FailReasonEnum> checkRule(RuleContext ruleContext, RuleConfig ruleConfig, TaggerDataDto taggerDataDto) {
        String configType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_SCENE_TYPE);
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_SCENE_VAL);
        TaggerDataDto.Scene scene = taggerDataDto.getScene();
        if (Objects.isNull(scene)) {
            return Pair.of(false, FailReasonEnum.RESULT_FIELDS_MISSING);
        }
        if (!configType.equals(scene.getSceneType())) {
            return Pair.of(false, FailReasonEnum.SCENE_TYPE_MISSED);
        }
        Set<String> valSet = Sets.newHashSet(SPLITTER_COMMA.splitToList(configVal));
        String secondScene = scene.getSceneSubType() + "-" + scene.getUserType();
        return valSet.contains(secondScene) ? Pair.of(true, null) : Pair.of(false, FailReasonEnum.SCENE_SECOND_TYPE_MISSED);
    }
}
