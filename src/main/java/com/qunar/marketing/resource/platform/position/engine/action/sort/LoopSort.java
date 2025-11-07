package com.qunar.marketing.resource.platform.position.engine.action.sort;

import com.alibaba.fastjson.JSONObject;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.MATERIAL_NAME;

@Slf4j
@Service
public class LoopSort implements ResourceSort {

    @Resource
    private RedisManager redisManager;

    public static final String LOOP_SORT_COUNT_KEY = "loop_sort_count_%s_%s";
    @QMapConfig(value = "resource.properties", key = "loopSortExpireSeconds", defaultValue = "86400")
    private Integer loopSortExpireSeconds;
    @Override
    public void sort(List<JSONObject> contentList, Set<String> sortElements, PositionStrategyContext.SortInfo sortInfo) {
        if (CollectionUtils.isEmpty(contentList) || CollectionUtils.isEmpty(sortElements)) {
            return;
        }
        if (StringUtils.isBlank(sortInfo.getUserName()) || sortInfo.getStrategyId() == null) {
            return;
        }
        //把需要排序的元素挑出来(根据素材的名字)
        List<JSONObject> shouldSortList = contentList.stream().filter(x -> sortElements.contains(x.getString(MATERIAL_NAME))).collect(Collectors.toList());
        //把需要参与排序的元素剔除掉，剩下的就是不需要参与排序的元素
        contentList.removeIf(x -> sortElements.contains(x.getString(MATERIAL_NAME)));

        //把头部的元素放到尾部，循环N次, 达到自动循环的效果
        String loopSortCountKey = String.format(LOOP_SORT_COUNT_KEY, sortInfo.getUserName(), sortInfo.getStrategyId());
        // 因为是个环形排序，所以循环N次后，又回到原点，所以计算一下需要调用几次
        int n = Integer.parseInt(StringUtils.defaultIfBlank(redisManager.get(loopSortCountKey), "0")) % shouldSortList.size();
        for (int i = 0; i < n; i++) {
            JSONObject element = shouldSortList.remove(0);
            shouldSortList.add(element);
        }
        //合并起来
        contentList.addAll(shouldSortList);
        redisManager.saveCountRedis(loopSortCountKey, loopSortExpireSeconds);
    }

    @Override
    public void prepareData(PositionStrategyContext strategyContext) {
        strategyContext.getResultInfo().addSortInfo(PositionStrategyContext.SortInfo.builder()
                .resourceSort(this)
                .userName(strategyContext.getUserRequestContext().getUserName())
                .strategyId(strategyContext.getConfigInfo().getOriginActivityStrategy().getId())
                .build());
    }
}
