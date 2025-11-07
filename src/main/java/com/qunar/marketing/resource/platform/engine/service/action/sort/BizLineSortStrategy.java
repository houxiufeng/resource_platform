package com.qunar.marketing.resource.platform.engine.service.action.sort;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.MATERIAL_NAME;

@Slf4j
@Service("BizLineSortStrategy")
public class BizLineSortStrategy implements SortHandleStrategy {

    @Override
    public ActionResult sort(List<JSONObject> contentList, Set<String> sortElements, ActionContext ruleContext)  {

        String biz = ruleContext.getReqContext().getBiz();
        if (StringUtils.isBlank(biz) || CollectionUtils.isEmpty(sortElements)) {
            log.info("BizLineSortStrategy biz is empty, userName=", ruleContext.getReqContext().getUserName());
            return ActionResult.skip(FailReasonEnum.BIZ_LINE_EMPTY);
        }
        //把需要排序的元素挑出来
        List<JSONObject> shouldSortList = contentList.stream().filter(x -> sortElements.contains(x.getString(MATERIAL_NAME))).collect(Collectors.toList());
        //把需要参与排序的元素剔除掉，剩下的就是不需要参与排序的元素
        contentList.removeIf(x -> sortElements.contains(x.getString(MATERIAL_NAME)));

        Map<Boolean, List<JSONObject>> partitionedMap = shouldSortList.stream().collect(Collectors.partitioningBy(x -> isBizLine(x.getString("name"), biz)));

        List<JSONObject> bizLineList = partitionedMap.get(true);
        List<JSONObject> notBizLineList = partitionedMap.get(false);

        //把业务线的元素放到前面
        contentList.addAll(bizLineList);
        contentList.addAll(notBizLineList);
        //排序完毕,把排序完的元素剔除掉,下次就不参与排序了
        Set<String> materialNames = bizLineList.stream().map(x -> x.getString(MATERIAL_NAME)).collect(Collectors.toSet());
        sortElements.removeAll(materialNames);
        return ActionResult.success();
    }


    private Boolean isBizLine(String bizLineStr, String biz) {
        if (StringUtils.isBlank(bizLineStr)) {
            return false;
        }
        //忽略大小写
        return Lists.newArrayList(bizLineStr.split(",")).stream().anyMatch(item -> item.toLowerCase().contains(biz.toLowerCase()));
    }
}
