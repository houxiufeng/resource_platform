package com.qunar.marketing.resource.platform.position.service.replace;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.invoker.DspAdvertInvoker;
import com.qunar.marketing.resource.platform.common.model.AdvertBannerResp;
import com.qunar.marketing.resource.platform.position.config.TrainBannerSizeConfig;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ReplaceContentEnum;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceContentRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.position.config.TrainBannerSizeConfig.getBannerSize;
import static com.qunar.marketing.resource.platform.position.enums.ImageTypeEnum.DYNAMIC_ISLAND;

/**
 * 火车banner广告替换策略
 * @author xiaokai.lin
 * @date 2024/6/17 18:47
 */
@Slf4j
@Service
public class TrainBannerAdvertReplaceStrategy extends ReplaceStrategy {

    @Resource
    private DspAdvertInvoker dspAdvertInvoker;

    @Override
    public void buildRelationshipField(ReplaceContentRequest request) {
        try {
            // 获取底图的尺寸
            TrainBannerSizeConfig.BannerSize bannerSize = getBannerSize(request.getActivityCode());
            if (bannerSize == null) {
                QMonitor.recordOne("train_banner_size_null");
                return;
            }
            // 获取普通底图
            UserRequestContext userRequestContext = request.getUserRequestContext();
            String cParam = userRequestContext.getCParam();
            String seq = request.getOrderList().get(0);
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
            Map<ReplaceContentEnum, String> newReplaceContentMap = Maps.newHashMap();
            if (StringUtils.isNotBlank(imageUrl)) {
                newReplaceContentMap.put(ReplaceContentEnum.IMAGE_URL, imageUrl);
            }
            if (StringUtils.isNotBlank(mainTitleUrl)) {
                newReplaceContentMap.put(ReplaceContentEnum.MAIN_TITLE_URL, mainTitleUrl);
            }
            if (StringUtils.isNotBlank(topTitleUrl)) {
                newReplaceContentMap.put(ReplaceContentEnum.TOP_TITLE_URL, topTitleUrl);
            }
            if (StringUtils.isNotBlank(clickURL)) {
                newReplaceContentMap.put(ReplaceContentEnum.JUMP_URL, clickURL);
            }
            request.setReplaceContentMap(newReplaceContentMap);
        } catch (Exception e) {
            log.error("train_banner_advert_replace_error, request:{}", JsonUtils.toJson(request), e);
            QMonitor.recordOne("train_banner_advert_replace_error");
        }
    }

    @Override
    public String getImageUrl(ReplaceContentRequest request) {
        Map<ReplaceContentEnum, String> replaceContentMap = request.getReplaceContentMap();
        if (replaceContentMap != null) {
            return replaceContentMap.get(ReplaceContentEnum.IMAGE_URL);
        }
        return null;
    }

    @Override
    public String getMainTitleUrl(ReplaceContentRequest request) {
        Map<ReplaceContentEnum, String> replaceContentMap = request.getReplaceContentMap();
        if (replaceContentMap != null) {
            return replaceContentMap.get(ReplaceContentEnum.MAIN_TITLE_URL);
        }
        return null;
    }

    @Override
    public String getTopTitleUrl(ReplaceContentRequest request) {
        Map<ReplaceContentEnum, String> replaceContentMap = request.getReplaceContentMap();
        if (replaceContentMap != null) {
            return replaceContentMap.get(ReplaceContentEnum.TOP_TITLE_URL);
        }
        return null;
    }

    @Override
    public String getJumpUrl(ReplaceContentRequest request) {
        Map<ReplaceContentEnum, String> replaceContentMap = request.getReplaceContentMap();
        if (replaceContentMap != null) {
            return replaceContentMap.get(ReplaceContentEnum.JUMP_URL);
        }
        return null;
    }
}
