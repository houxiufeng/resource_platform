package com.qunar.marketing.resource.platform.position.engine.action.sort;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.MATERIAL_NAME;

@Slf4j
@Service
public class IntentionSort implements ResourceSort {

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;

    @Override
    public void sort(List<JSONObject> contentList, Set<String> sortElements, PositionStrategyContext.SortInfo sortInfo) {

        String intentionBizLine = sortInfo.getIntentionBizLine();
        if (StringUtils.isBlank(intentionBizLine) || CollectionUtils.isEmpty(sortElements)) {
            return;
        }
        //把需要排序的元素挑出来
        List<JSONObject> shouldSortList = contentList.stream().filter(x -> sortElements.contains(x.getString(MATERIAL_NAME))).collect(Collectors.toList());
        //把需要参与排序的元素剔除掉，剩下的就是不需要参与排序的元素
        contentList.removeIf(x -> sortElements.contains(x.getString(MATERIAL_NAME)));

        List<JSONObject> bizLineList = shouldSortList.stream().filter(x -> isIntentionBizLine(x.getString("bizLine"), intentionBizLine)).collect(Collectors.toList());
        List<JSONObject> notBizLineList = shouldSortList.stream().filter(x -> !isIntentionBizLine(x.getString("bizLine"), intentionBizLine)).collect(Collectors.toList());
        //把意图业务线的元素放到前面
        contentList.addAll(bizLineList);
        contentList.addAll(notBizLineList);
        //排序完毕,把排序完的元素剔除掉,下次就不参与排序了
        Set<String> materialNames = bizLineList.stream().map(x -> x.getString(MATERIAL_NAME)).collect(Collectors.toSet());
        sortElements.removeAll(materialNames);
    }

    @Override
    public void prepareData(PositionStrategyContext strategyContext) {
        UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(strategyContext.getUserRequestContext(), null);
        if (userIntention == null || StringUtils.isBlank(userIntention.getIntentionBiz())) {
            return;
        }
        strategyContext.getResultInfo().addSortInfo(PositionStrategyContext.SortInfo.builder()
                .resourceSort(this)
                .intentionBizLine(userIntention.getIntentionBiz())
                .strategyId(strategyContext.getConfigInfo().getOriginActivityStrategy().getId())
                .build());
    }

    private Boolean isIntentionBizLine(String bizLineStr, String intentionBizLine) {
        if (StringUtils.isBlank(bizLineStr)) {
            return false;
        }
        return Lists.newArrayList(bizLineStr.split(",")).contains(intentionBizLine);
    }
}
