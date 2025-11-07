package com.qunar.marketing.resource.platform.engine.service.action.pop;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserInfoDqInvoker;
import com.qunar.marketing.resource.platform.common.model.RealNameVo;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Optional;


/**
 * @Author zichengc.li
 * @Date 2025/2/27 10:17
 * @Description 实名认证弹窗-策略
 */
@Slf4j
@Service("realNamePopStrategy")
public class RealNamePopStrategy implements PopHandleStrategy<RealNameVo> {

    @Resource
    private UserInfoDqInvoker userInfoDqInvoker;


    @Override
    public RealNameVo fetchPopBasic(ActionContext actionContext) {
        return userInfoDqInvoker.queryUserRealNameInfo(actionContext.getReqContext().getUserId());
    }


    @Override
    public String buildPopResult(ActionContext actionContext, RealNameVo result) {
        String userId = actionContext.getReqContext().getUserId();
        String userName = actionContext.getReqContext().getUserName();

        boolean pass = Optional.ofNullable(result).map(RealNameVo::getRealAuthRank).map(rank -> rank < 2).orElse(false);
        if (!pass) {
            log.info("realNamePopStrategy_not_pass, userName={}, userId={}", userName, userId);
            return null;
        }
        List<JSONObject> materialList = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        if (CollectionUtils.isEmpty(materialList)) {
            log.info("realNamePopStrategy_material_config_empty, userName={}, userId={}", userName, userId);
            return null;
        }
        BasePopInfo basePopInfo = buildPopInfo(materialList.get(0));
        basePopInfo.setResourceActivityCode(actionContext.getStrategyConfig().getActivityCode());
        return JsonUtils.toJson(Lists.newArrayList(basePopInfo));
    }


    public BasePopInfo buildPopInfo(JSONObject json) {
        BasePopInfo hotelTaskPopVo = new BasePopInfo();
        hotelTaskPopVo.setPopType(1);
        hotelTaskPopVo.setImageUrl(json.getString("imageUrl"));
        hotelTaskPopVo.setJumpUrl(json.getString("jumpUrl"));
        hotelTaskPopVo.setActivityId("verification");
        hotelTaskPopVo.setBusinessType("finance");
        return hotelTaskPopVo;
    }


}
