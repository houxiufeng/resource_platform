package com.qunar.marketing.resource.platform.engine.service.action.sort;

import com.alibaba.fastjson.JSONObject;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.MATERIAL_NAME;

/**
 * @Author zichengc.li
 * @Date 2024/12/25 20:20
 * @Description
 */
@Service("LoopSortStrategy")
public class LoopSortStrategy implements SortHandleStrategy {

    public static final String LOOP_SORT_COUNT_KEY = "loop_sort_count_%s_%s";

    @QMapConfig(value = "resource.properties", key = "loopSortExpireSeconds", defaultValue = "86400")
    private Integer loopSortExpireSeconds;

    @Resource
    private RedisManager redisManager;


    @Override
    public ActionResult sort(List<JSONObject> contentList, Set<String> sortElements, ActionContext ruleContext) {
        if (CollectionUtils.isEmpty(contentList)
                || CollectionUtils.isEmpty(sortElements)
                || StringUtils.isBlank(ruleContext.getReqContext().getUserName())) {
            return ActionResult.skip(FailReasonEnum.PARAM_ILLEGAL);
        }

        // 把需要排序的元素挑出来(根据素材的名字)
        List<JSONObject> shouldSortList = contentList.stream().filter(x -> sortElements.contains(x.getString(MATERIAL_NAME))).collect(Collectors.toList());

        // 把需要参与排序的元素剔除掉，剩下的就是不需要参与排序的元素
        contentList.removeIf(x -> sortElements.contains(x.getString(MATERIAL_NAME)));

        // 把头部的元素放到尾部，循环N次, 达到自动循环的效果
        String loopSortCountKey = String.format(LOOP_SORT_COUNT_KEY, ruleContext.getReqContext().getUserName(), ruleContext.getStrategyConfig().getId());

        // 因为是个环形排序，所以循环N次后，又回到原点，所以计算一下需要调用几次
        int n = Integer.parseInt(StringUtils.defaultIfBlank(redisManager.get(loopSortCountKey), "0")) % shouldSortList.size();
        for (int i = 0; i < n; i++) {
            JSONObject element = shouldSortList.remove(0);
            shouldSortList.add(element);
        }

        // 合并起来
        contentList.addAll(shouldSortList);
        redisManager.saveCountRedis(loopSortCountKey, loopSortExpireSeconds);

        return ActionResult.success();
    }


}
