package com.qunar.marketing.resource.platform.position.service.ingest;

import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.ImageLottiePopVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
public class MembershipGiftPackUpgradeIngestor implements Ingestor<ImageLottiePopVo, Map<String, String>>{
    @Override
    public ImageLottiePopVo ingestData(Map<String, String> data, String destination, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo) {
        ImageLottiePopVo imageLottiePopVo = new ImageLottiePopVo();
        imageLottiePopVo.setPopType(2);
        imageLottiePopVo.setActivityId("membership_gift_pack_upgrade");
        imageLottiePopVo.setBusinessType("mine_page_pop");
        imageLottiePopVo.setImageUrl(data.get("imageUrl"));
        Optional.ofNullable(data.get("imageHeight")).ifPresent(x -> imageLottiePopVo.setImageHeight(Integer.parseInt(x)));
        Optional.ofNullable(data.get("imageWidth")).ifPresent(x -> imageLottiePopVo.setImageWidth(Integer.parseInt(x)));
        imageLottiePopVo.setJumpUrl(data.get("jumpUrl"));
        imageLottiePopVo.setLottieZip(data.get("lottieZip"));
        return imageLottiePopVo;
    }
}
