package com.qunar.marketing.resource.platform.engine.service.action.pop;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.invoker.CouponInvoker;
import com.qunar.marketing.resource.platform.common.model.ThorCouponData;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

import static com.qunar.marketing.resource.platform.engine.constants.ActionConstant.COUPON_DATA;

/**
 * @Author zichengc.li
 * @Date 2025/3/19 14:46
 * @Description thor查发券接口（新、老客券）
 */
@Slf4j
@Service("thorDefaultPopStrategy")
public class ThorDefaultPopStrategy implements PopHandleStrategy<ThorCouponData> {

    @Resource
    private CouponInvoker couponInvoker;


    @Override
    public ThorCouponData fetchPopBasic(ActionContext actionContext) {
        List<JSONObject> tList = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        String couponCode = tList.get(0).getString("couponCode");
        return couponInvoker.grantCouponBySourceV2(actionContext.getReqContext().getUserName(), couponCode, "MARKET", "ziyuanwei", actionContext.getResourceContext().getIdentityEnumList());
    }


    @Override
    public String buildPopResult(ActionContext actionContext, ThorCouponData result) {
        if (CollectionUtils.isEmpty(result.getSuccess())) {
            QMonitor.recordOne("thorDefaultPopStrategy_coupon_success_empty");
            return null;
        }

        // 反序列化素材配置
        List<JSONObject> materialList = JsonUtils.fromJson(actionContext.getStrategyConfig().getContentConfig(), JsonUtils.buildCollectionType(List.class, JSONObject.class));
        if (CollectionUtils.isEmpty(materialList)) {
            QMonitor.recordOne("thorDefaultPopStrategy_material_config_empty");
            return null;
        }

        // 封装券结果
        materialList.get(0).put(COUPON_DATA, result);
        actionContext.getResourceContext().setCardTypeEnum(CardTypeEnum.GIFT);
        return JsonUtils.toJson(materialList);
    }


}

