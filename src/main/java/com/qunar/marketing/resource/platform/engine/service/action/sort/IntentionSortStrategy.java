package com.qunar.marketing.resource.platform.engine.service.action.sort;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.MATERIAL_NAME;

/**
 * @Author zichengc.li
 * @Date 2024/12/25 20:19
 * @Description
 */
@Service("IntentionSortStrategy")
public class IntentionSortStrategy implements SortHandleStrategy {

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @Override
    public ActionResult sort(List<JSONObject> contentList, Set<String> sortElements, ActionContext ruleContext) {
        if (CollectionUtils.isEmpty(sortElements)) {
            return ActionResult.skip(FailReasonEnum.PARAM_ILLEGAL);
        }

        // 查询用户意图接口
        UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(ruleContext.getReqContext(), null);
        if (Objects.isNull(userIntention) || StringUtils.isBlank(userIntention.getIntentionBiz())) {
            return ActionResult.skip(FailReasonEnum.INTENTION_QUERY_EMPTY);
        }

        // 把需要排序的元素挑出来
        List<JSONObject> shouldSortList = contentList.stream().filter(x -> sortElements.contains(x.getString(MATERIAL_NAME))).collect(Collectors.toList());
        // 把需要参与排序的元素剔除掉，剩下的就是不需要参与排序的元素
        contentList.removeIf(x -> sortElements.contains(x.getString(MATERIAL_NAME)));

        List<JSONObject> bizLineList = shouldSortList.stream().filter(x -> isIntentionBizLine(x.getString("bizLine"), userIntention.getIntentionBiz())).collect(Collectors.toList());
        List<JSONObject> notBizLineList = shouldSortList.stream().filter(x -> !isIntentionBizLine(x.getString("bizLine"), userIntention.getIntentionBiz())).collect(Collectors.toList());

        // 把意图业务线的元素放到前面
        contentList.addAll(bizLineList);
        contentList.addAll(notBizLineList);

        // 排序完毕,把排序完的元素剔除掉,下次就不参与排序了
        Set<String> materialNames = bizLineList.stream().map(x -> x.getString(MATERIAL_NAME)).collect(Collectors.toSet());
        sortElements.removeAll(materialNames);

        return ActionResult.success();
    }


    private Boolean isIntentionBizLine(String bizLineStr, String intentionBizLine) {
        if (StringUtils.isBlank(bizLineStr)) {
            return false;
        }
        return Lists.newArrayList(bizLineStr.split(",")).contains(intentionBizLine);
    }


}
