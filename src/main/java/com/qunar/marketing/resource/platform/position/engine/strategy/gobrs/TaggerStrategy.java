package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.invoker.TagInvoker;
import com.qunar.marketing.resource.platform.common.model.TagInfoResp;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.enums.TagUniqueEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * tag标签策略
 * @author xiaokai.lin
 * @date 2024/1/22 11:39
 */
@Slf4j
@Task(value = "tagger")
@StrategyInfo(name = "tag标签", code = "tagger", desc = "tag标签")
public class TaggerStrategy extends AbstractPositionStrategy {

    @Resource
    private TagInvoker tagInvoker;

    private static final String TAGGER = "tagger";

    private static final String TAG_CODE = "tagCode";

    private static final String TAG_MATCH = "tagMatch";

    private static final String TAG_UNIQUE = "tagUnique";

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取策略配置
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String tagCode = conditionConfig.getValue1();
        String tagUnique = conditionConfig.getValue2();
        String tagMatch = conditionConfig.getValue3();


        // 获取用户信息
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        TagUniqueEnum tagUniqueEnum = TagUniqueEnum.getByCode(tagUnique);
        String tagKey = tagUniqueEnum.getTagUnique(userRequestContext);
        // 调标签接口匹配
        String tagResult = tagInvoker.queryTag(tagKey, tagCode);
        if (StringUtils.isBlank(tagResult)) {
            log.info("tagger_strategy_result_is_blank, tagKey:{}", tagKey);
            QMonitor.recordOne("tagger_strategy_result_is_blank");
            return createFailedResult(strategyContext, String.format("tagCode=%s,tagUnique=%s,tagMatch=%s", tagCode, tagUnique, tagMatch));
        }
        // 匹配标签返回值
        if (StringUtils.isNotBlank(tagMatch) && tagMatch.equals(tagResult)) {
            return createSuccessResult(strategyContext, String.format("tagCode=%s,tagUnique=%s,tagMatch=%s", tagCode, tagUnique, tagMatch));
        }
        return createFailedResult(strategyContext, String.format("tagCode=%s,tagUnique=%s,tagMatch=%s,tagResult=%s", tagCode, tagUnique, tagMatch, tagResult));
    }


    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{TAG_CODE, TAG_UNIQUE, TAG_MATCH};
    }

    @Override
    public String checkMngParam(List<CrowdCondition> crowdConditionList) {
        // 校验标签编码是否为空
        CrowdCondition tagCodeCondition = crowdConditionList.stream().filter(crowdCondition ->
                crowdCondition.getConfigKey().equals(TAG_CODE)).findFirst().orElse(null);
        if (tagCodeCondition == null || tagCodeCondition.getValue() == null) {
            return "code:" + TAGGER + " configKey:" + TAG_CODE + " 值不能为空";
        }
        // 校验标签编码是否存在
        TagInfoResp.TagData tagData = tagInvoker.queryTagInfo(tagCodeCondition.getValue());
        if (tagData == null) {
            return "code:" + TAGGER + " configKey:" + TAG_CODE + " 标签不存在";
        }
        // 校验标签主键是否为空
        CrowdCondition tagUniqueCondition = crowdConditionList.stream().filter(crowdCondition ->
                crowdCondition.getConfigKey().equals(TAG_UNIQUE)).findFirst().orElse(null);
        if (tagUniqueCondition == null || tagUniqueCondition.getValue() == null) {
            return "code:" + TAGGER + " configKey:" + TAG_UNIQUE + " 值不能为空";
        }
        // 校验标签主键是否正确
        if (!tagUniqueCondition.getValue().equals(tagData.getTagUnique())) {
            return "code:" + TAGGER + " configKey:" + TAG_UNIQUE + " 主键不正确";
        }
        // 校验匹配值是否为空
        CrowdCondition tagMatchCondition = crowdConditionList.stream().filter(crowdCondition ->
                crowdCondition.getConfigKey().equals(TAG_MATCH)).findFirst().orElse(null);
        if (tagMatchCondition == null || tagMatchCondition.getValue() == null) {
            return "code:" + TAGGER + " configKey:" + TAG_MATCH + " 值不能为空";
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
        tagCodeCondition.setCode(TAGGER);
        tagCodeCondition.setName("标签编码");
        tagCodeCondition.setConfigKey(TAG_CODE);
        crowdConditions.add(tagCodeCondition);
        // 标签主键
        CrowdCondition tagUniqueCondition = new CrowdCondition();
        tagUniqueCondition.setValue(crowdCondition.getConditionConfig().getValue2());
        tagUniqueCondition.setCode(TAGGER);
        tagUniqueCondition.setName("标签主键");
        tagUniqueCondition.setConfigKey(TAG_UNIQUE);
        crowdConditions.add(tagUniqueCondition);
        // 匹配值
        CrowdCondition tagMatchCondition = new CrowdCondition();
        tagMatchCondition.setValue(crowdCondition.getConditionConfig().getValue3());
        tagMatchCondition.setCode(TAGGER);
        tagMatchCondition.setName("匹配值");
        tagMatchCondition.setConfigKey(TAG_MATCH);
        crowdConditions.add(tagMatchCondition);
        return crowdConditions;
    }
}
