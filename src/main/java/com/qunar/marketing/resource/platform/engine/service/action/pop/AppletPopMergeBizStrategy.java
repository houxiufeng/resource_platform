package com.qunar.marketing.resource.platform.engine.service.action.pop;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.ResourcePerceptionCouponDqInvoker;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

import static com.qunar.marketing.resource.platform.common.enums.CouponQueryTypeEnum.MARKET_MERGE_BIZ_COUPON;
import static com.qunar.marketing.resource.platform.engine.constants.ActionConstant.COUPON_DATA;

/**
 * 小程序流程券感知-弹窗策略（合并业务线券）
 * @author xiaokai.lin
 * @date 2025/4/11 17:54
 */
@Slf4j
@Service("appletPopMergeBizStrategy")
public class AppletPopMergeBizStrategy implements PopHandleStrategy<CouponData> {

    @Resource
    private ResourcePerceptionCouponDqInvoker resourcePerceptionCouponDqInvoker;

    @Override
    public CouponData fetchPopBasic(ActionContext actionContext) {
        UserRequestContext reqContext = actionContext.getReqContext();
        return resourcePerceptionCouponDqInvoker.queryGrantPerceptionCoupon(reqContext.getUserName(), reqContext.getActivityId(), reqContext.getBiz(), reqContext.getCParam(), MARKET_MERGE_BIZ_COUPON.getCode());
    }

    @Override
    public String buildPopResult(ActionContext actionContext, CouponData result) {
        // 反序列化素材配置
        List<JSONObject> materialList = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        if (CollectionUtils.isEmpty(materialList)) {
            QMonitor.recordOne("appletPerceptionPopStrategy_material_config_empty");
            return null;
        }

        // 封装券结果
        materialList.get(0).put(COUPON_DATA, result);
        actionContext.getResourceContext().setCardTypeEnum(CardTypeEnum.NEW_USER_GIFT);
        return JsonUtils.toJson(materialList);
    }
}
