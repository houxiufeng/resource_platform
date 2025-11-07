package com.qunar.marketing.resource.platform.api.service.adapter;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.*;
import com.qunar.marketing.resource.platform.position.render.RenderResult;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.*;

/**
 * 通用资源位结果适配封装
 *
 * @Author huihui.yan
 * @Date 2025/1/21
 * @Description
 */

@Slf4j
@Service("NewKingkongResultAdapterService")
public class NewKingkongResultAdapterService implements ResultAdapterService {

    /**
     * 金刚位code list
     */
    @QMapConfig(value = "resource.properties", key = "market_pos_list", defaultValue = "kingkong_one,kingkong_two,kingkong_three,kingkong_four")
    private static List<String> MARKET_POS_LIST;

    /**
     * 排行榜位code
     */
    @QMapConfig(value = "resource.properties", key = "rank_pos", defaultValue = "kingkong_five")
    private static String RANK_POS;

    @QMapConfig(value = "resource.properties", key = "promotion_pos", defaultValue = "kingkong_promotion")
    private static String PROMOTION_POS;

    @QMapConfig(value = "resource.properties", key = "template_id", defaultValue = "pp_home_marketing_five")
    private static String TEMPLATE_ID;

    @QMapConfig(value = "resource.properties", key = "kingkong_max_rank_count", defaultValue = "5")
    private static int kingkongMaxRankCount;

    @Resource
    private ResourcePositionService resourcePositionService;


    @Override
    public RenderResult adapter(UserRequestContext userRequestContext, ResourceGroupResult resourcePositionResult) {
        if (resourcePositionResult == null || CollectionUtils.isEmpty(resourcePositionResult.getResources())) {
            return null;
        }
        // 获取客户端时间戳
        Pair<String, String> uidAndTimeStamp = resourcePositionService.getUidAndTimeStamp(userRequestContext.getCParam());
        String timeStamp = Objects.nonNull(uidAndTimeStamp) ? uidAndTimeStamp.getRight() : StringUtils.EMPTY;
        KingKongResult result = new KingKongResult();
        result.setLogObject(new LogObject(timeStamp));
        for (ResourceResult resource : (List<ResourceResult>) resourcePositionResult.getResources()) {
            buildKingKongResult(result, resource);
        }
        // 前四个金刚位有一个有缺失或者第五个金刚位没有任何值，那么不返回数据
        if (result.getMarketList().size() < 4 || result.getRankList().size() < 1) {
            QMonitor.recordOne("kingkong_missing_data");
            log.error("kingkong_missing_data, result:{}", JsonUtils.toJson(result));
            return null;
        }
        Map<String, Object> map = new HashMap<>();
        map.put("fiveMarketing", result);
        return new RenderResult(map);
    }


    private void buildKingKongResult(KingKongResult result, ResourceResult resourceResult) {
        String activityCode = resourceResult.getActivityCode();
        if (MARKET_POS_LIST.contains(resourceResult.getPosCode())) {
            JSONObject twoImageTwoTextVo = (JSONObject) Optional.ofNullable(resourceResult.getSourceMaterial()).map(x -> x.get(0)).orElse(null);
            if (twoImageTwoTextVo != null) {
                KingKongVo kingKongVo = new KingKongVo();
                kingKongVo.setTemplateId(TEMPLATE_ID);
                kingKongVo.setDataSource(buildKingKongCommonData(twoImageTwoTextVo, activityCode));
                result.getMarketList().add(kingKongVo);
            }
        } else if (RANK_POS.equals(resourceResult.getPosCode())) {
            List<JSONObject> sourceMaterial = resourceResult.getSourceMaterial();
            //默认最多只显示5帧数据
            for (int i = 0; i < Math.min(sourceMaterial.size(), kingkongMaxRankCount); i++) {
                KingKongVo kingKongVo = new KingKongVo();
                kingKongVo.setTemplateId(TEMPLATE_ID);
                kingKongVo.setDataSource(buildKingKongCommonData(sourceMaterial.get(i), activityCode));
                result.getRankList().add(kingKongVo);
            }
        } else if (PROMOTION_POS.equals(resourceResult.getPosCode())) {
            JSONObject oneTitleOneImgConfigVo = (JSONObject) Optional.ofNullable(resourceResult.getSourceMaterial()).map(x -> x.get(0)).orElse(null);
            if (oneTitleOneImgConfigVo != null) {
                result.setPromotion(buildKingKongPromotionData(oneTitleOneImgConfigVo, activityCode));
            }
        }
    }

    private KingKongCommonData buildKingKongCommonData(JSONObject twoImageTwoTextVo, String activityCode) {
        KingKongCommonData kingKongCommonData = new KingKongCommonData();
        kingKongCommonData.setTitleUrl(twoImageTwoTextVo.getString("imageUrl"));
        kingKongCommonData.setTitleText(twoImageTwoTextVo.getString("copyWriting"));
        kingKongCommonData.setCity(twoImageTwoTextVo.getString("city"));
        kingKongCommonData.setLeftCity(twoImageTwoTextVo.getString("leftCity"));
        kingKongCommonData.setRightCity(twoImageTwoTextVo.getString("rightCity"));
        kingKongCommonData.setRightBottomUrl(twoImageTwoTextVo.getString("imageUrlTwo"));
        kingKongCommonData.setMarkerText(twoImageTwoTextVo.getString("copyWritingTwo"));
        kingKongCommonData.setJumpUrl(twoImageTwoTextVo.getString("jumpUrl"));
        kingKongCommonData.setResourceActivityCode(activityCode);
        return kingKongCommonData;
    }

    private KingKongPromotionData buildKingKongPromotionData(JSONObject oneTitleOneImgConfigVo, String activityCode) {
        KingKongPromotionData kingKongPromotionData = new KingKongPromotionData();
        kingKongPromotionData.setBgUrl(oneTitleOneImgConfigVo.getString("imageUrl"));
        kingKongPromotionData.setJumpUrl(oneTitleOneImgConfigVo.getString("jumpUrl"));
        kingKongPromotionData.setLottieUrl(oneTitleOneImgConfigVo.getString("lottieUrl"));
        kingKongPromotionData.setWideScreenRatio(oneTitleOneImgConfigVo.getString("wideScreenRatio"));
        kingKongPromotionData.setResourceActivityCode(activityCode);
        return kingKongPromotionData;
    }

    @Data
    private static class KingKongResult {
        /**
         * 金刚位前4个
         */
        List<KingKongVo> marketList = Lists.newArrayListWithCapacity(4);
        /**
         * 金刚位第五个
         */
        List<KingKongVo> rankList = Lists.newArrayList();
        /**
         * 金刚位大促
         */
        private KingKongPromotionData promotion;
        /**
         * 埋点数据
         */
        private LogObject logObject;
    }

    @Data
    @AllArgsConstructor
    private static class LogObject {
        /**
         * 埋点数据
         */
        private String timeStamp;
    }


}
