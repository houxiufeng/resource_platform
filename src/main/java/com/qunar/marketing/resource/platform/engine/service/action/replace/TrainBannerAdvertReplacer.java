package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.invoker.DspAdvertInvoker;
import com.qunar.marketing.resource.platform.common.model.AdvertBannerResp;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.config.TrainBannerSizeConfig;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.position.config.TrainBannerSizeConfig.getBannerSize;
import static com.qunar.marketing.resource.platform.position.enums.ImageTypeEnum.DYNAMIC_ISLAND;

/**
 * @Author zichengc.li
 * @Date 2025/1/7 15:26
 * @Description 火车票广告Banner 替换
 */
@Slf4j
@Service("TrainBannerAdvertReplacer")
public class TrainBannerAdvertReplacer extends AbstractReplacer {

    @Resource
    private DspAdvertInvoker dspAdvertInvoker;


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        try {
            // 获取底图的尺寸
            TrainBannerSizeConfig.BannerSize bannerSize = getBannerSize(replaceRequest.getActionContext().getStrategyConfig().getActivityCode());
            if (bannerSize == null) {
                QMonitor.recordOne("train_banner_size_null");
                return fieldResultMap;
            }
            // 获取普通底图
            UserRequestContext userRequestContext = replaceRequest.getActionContext().getReqContext();
            String cParam = userRequestContext.getCParam();
            String seq = replaceRequest.getFrameList().get(0);
            AdvertBannerResp advertBanner = dspAdvertInvoker.getAdvertBanner(cParam, seq, bannerSize.getImageSize());
            String imageUrl = Optional.ofNullable(advertBanner).map(AdvertBannerResp::getImageURL).orElse(null);
            String clickURL = Optional.ofNullable(advertBanner).map(AdvertBannerResp::getClickURL).orElse(null);
            // 获取灵动岛图
            String mainTitleUrl = null, topTitleUrl = null;
            if (DYNAMIC_ISLAND.name().equals(userRequestContext.getImageType())) {
                AdvertBannerResp islandBanner = dspAdvertInvoker.getAdvertBanner(cParam, seq, bannerSize.getIslandImageSize());
                topTitleUrl = Optional.ofNullable(islandBanner).map(AdvertBannerResp::getImageURL).orElse(null);
            } else {
                AdvertBannerResp fringeBanner = dspAdvertInvoker.getAdvertBanner(cParam, seq, bannerSize.getIslandImageSize());
                mainTitleUrl = Optional.ofNullable(fringeBanner).map(AdvertBannerResp::getImageURL).orElse(null);
            }
            // 保存替换素材
            fieldResultMap.put(FieldConstant.IMAGE_URL, imageUrl);
            fieldResultMap.put(FieldConstant.MAIN_TITLE_URL, mainTitleUrl);
            fieldResultMap.put(FieldConstant.TOP_TITLE_URL, topTitleUrl);
            fieldResultMap.put(FieldConstant.JUMP_URL, clickURL);
        } catch (Exception e) {
            log.error("train_banner_advert_replace_error, request:", e);
            QMonitor.recordOne("train_banner_advert_replace_error");
        }
        return fieldResultMap;
    }


}
