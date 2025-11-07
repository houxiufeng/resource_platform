package com.qunar.marketing.resource.platform.engine.service.action.pop;

import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.QunarFloatRemindDqInvoker;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.model.FinancialCardPopVo;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.popup.ImageLottiePopVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Optional;


/**
 * @Author zichengc.li
 * @Date 2025/2/27 10:17
 * @Description 金融卡浮层-策略
 */
@Slf4j
@Service("financialCardFloatStrategy")
public class FinancialCardFloatStrategy implements PopHandleStrategy<FinancialCardPopVo> {

    @Resource
    private QunarFloatRemindDqInvoker qunarFloatRemindInvoker;


    @Override
    public FinancialCardPopVo fetchPopBasic(ActionContext actionContext) {
        UserRequestContext userRequestContext = actionContext.getReqContext();
        Cparam cparam = Optional.ofNullable(userRequestContext.getCParam()).map(s -> JsonUtils.fromJson(s, Cparam.class)).orElse(null);
        CommonUtils.checkNotNull(cparam, "cparam is null", "FinancialCardFloatActionStrategy_cParam_null");
        return qunarFloatRemindInvoker.queryFinancialCardFloat(cparam);
    }


    @Override
    public String buildPopResult(ActionContext actionContext, FinancialCardPopVo result) {
        ImageLottiePopVo imageLottiePopVo = new ImageLottiePopVo();
        imageLottiePopVo.setFloatType(2);
        imageLottiePopVo.setImageUrl(result.getImageUrl());
        imageLottiePopVo.setLottieZip(result.getLottieZip());
        imageLottiePopVo.setJumpUrl(result.getJumpUrl());
        imageLottiePopVo.setImageWidth(result.getImageWidth());
        imageLottiePopVo.setImageHeight(result.getImageHeight());
        imageLottiePopVo.setActivityId(result.getActivityId());
        imageLottiePopVo.setBusinessType(result.getBusinessType());
        imageLottiePopVo.setResourceActivityCode(actionContext.getStrategyConfig().getActivityCode());
        return JsonUtils.toJson(Lists.newArrayList(imageLottiePopVo));
    }


}
