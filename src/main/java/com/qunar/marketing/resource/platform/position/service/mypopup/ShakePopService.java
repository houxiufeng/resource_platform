package com.qunar.marketing.resource.platform.position.service.mypopup;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.api.invoker.MessageRecognitionDqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.model.ShakePopupVo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import com.qunar.marketing.resource.platform.position.model.popup.ImageLottiePopVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Objects;

@Slf4j
@Service
public class ShakePopService extends AbstractPopupDataService {

    private static final String SHAKE = "shake";
    private static final String XHSYAOYIYAO = "xhsYaoyiyao";
    private static final String XHS = "xhs";
    @QMapConfig(value = "resource.properties", key = "shake.pop.scenes", defaultValue = "my_page")
    private static String scenes;
    @QMapConfig(value = "resource.properties", key = "shake.pop.scenesType", defaultValue = "shark")
    private static String scenesType;
    @Resource
    private MessageRecognitionDqInvoker messageRecognitionDqInvoker;

    @Override
    public BasePopInfo getPopInfo(String userName, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo, Cparam cparam, BParam bparam) throws ServiceException {
        if (!Objects.equals(bparam.getBusinessSource(), SHAKE)) {
            log.info("ShakePopService businessSource is not shake, businessSource={}, userName={}", bparam.getBusinessSource(), userName);
            return null;
        }
        return buildPopInfo(messageRecognitionDqInvoker.queryShakePopupData(scenes, scenesType, ""));
    }

    public BasePopInfo buildPopInfo(ShakePopupVo data) {
        if (data == null) {
            return null;
        }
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
