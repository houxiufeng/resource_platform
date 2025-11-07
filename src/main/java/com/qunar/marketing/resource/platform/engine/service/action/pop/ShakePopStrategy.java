package com.qunar.marketing.resource.platform.engine.service.action.pop;

import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.MessageRecognitionDqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.ShakePopupVo;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import com.qunar.marketing.resource.platform.position.model.popup.ImageLottiePopVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.Optional;


/**
 * @Author zichengc.li
 * @Date 2025/2/27 10:17
 * @Description 分享助力弹窗-策略
 */
@Slf4j
@Service("shakePopStrategy")
public class ShakePopStrategy implements PopHandleStrategy<ShakePopupVo> {

    private static final String XHS = "xhs";

    private static final String SHAKE = "shake";

    private static final String XHSYAOYIYAO = "xhsYaoyiyao";

    @QMapConfig(value = "resource.properties", key = "shake.pop.scenes", defaultValue = "my_page")
    private static String scenes;

    @QMapConfig(value = "resource.properties", key = "shake.pop.scenesType", defaultValue = "shark")
    private static String scenesType;

    @Resource
    private MessageRecognitionDqInvoker messageRecognitionDqInvoker;


    @Override
    public ShakePopupVo fetchPopBasic(ActionContext actionContext) {
        UserRequestContext userRequestContext = actionContext.getReqContext();
        BParam bParam = Optional.ofNullable(userRequestContext.getBParam()).map(s -> JsonUtils.fromJson(s, BParam.class)).orElse(null);
        CommonUtils.checkNotNull(bParam, "bParam is null", "shakePopStrategy_bParam_null");
        if (!Objects.equals(bParam.getBusinessSource(), SHAKE)) {
            log.info("shakePopStrategy businessSource is not shake, businessSource={}, userName={}", bParam.getBusinessSource(), userRequestContext.getUserName());
            return null;
        }
        return messageRecognitionDqInvoker.queryShakePopupData(scenes, scenesType, "");
    }


    @Override
    public String buildPopResult(ActionContext actionContext, ShakePopupVo result) {
        BasePopInfo basePopInfo = buildPopInfo(result);
        if (basePopInfo == null) {
            log.info("shakePopStrategy result null, userName={}", actionContext.getReqContext().getUserName());
            return null;
        }
        basePopInfo.setResourceActivityCode(actionContext.getStrategyConfig().getActivityCode());
        return JsonUtils.toJson(Lists.newArrayList(basePopInfo));
    }


    public BasePopInfo buildPopInfo(ShakePopupVo data) {
        ImageLottiePopVo imageLottiePopVo = new ImageLottiePopVo();
        imageLottiePopVo.setPopType(15);
        imageLottiePopVo.setJumpUrl(data.getJumpUrl());
        imageLottiePopVo.setLottieZip(data.getLottieZip());
        imageLottiePopVo.setLottieWidth(data.getWidth());
        imageLottiePopVo.setLottieHeight(data.getHeight());
        imageLottiePopVo.setWaitTimeMill(data.getWaitTimeMill());
        imageLottiePopVo.setTimeoutMill(data.getTimeoutMill());
        imageLottiePopVo.setActivityId(XHSYAOYIYAO);
        imageLottiePopVo.setBusinessType(XHS);
        return imageLottiePopVo;
    }


}
