package com.qunar.marketing.resource.platform.api.service.adapter;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.ContentCardDqInvoker;
import com.qunar.marketing.resource.platform.api.service.ResourceProcessService;
import com.qunar.marketing.resource.platform.common.model.ContentCardResp;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.yaoka.*;
import com.qunar.marketing.resource.platform.position.enums.ClientTimeParseEnum;
import com.qunar.marketing.resource.platform.position.model.vo.FourGraphOneTextVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import com.qunar.marketing.resource.platform.position.render.RenderResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 老四大金刚结果适配封装
 *
 * @Author huihui.yan
 * @Date 2025/1/21
 * @Description
 */

@Slf4j
@Service("OldKingkongResultAdapterService")
public class OldKingkongResultAdapterService implements ResultAdapterService {

    @Resource
    private ResourceProcessService resourceProcessService;

    @Resource
    private ContentCardDqInvoker contentCardDqInvoker;

    @QMapConfig(value = "pos_activity_config.properties", key = "group_position_submit_common_future_timeout_mill", defaultValue = "1000")
    private Long groupPositionCommonSubmitFutureTimeoutMill;

    @QMapConfig(value = "pos_activity_config.properties", key = "yaoka_abTest_code", defaultValue = "231023_sc_cpyyb_201010_sc_dijiarili")
    private String yaoKaAbTestCode;

    @QMapConfig(value = "pos_activity_config.properties", key = "yaoka_abTest_buckets", defaultValue = "B")
    private List<String> yaokaAbTestBuckets;

    @QMapConfig(value = "pos_activity_config.properties", key = "replace_sub_title", defaultValue = "true")
    private boolean replaceSubTitle;

    @QMapConfig(value = "pos_activity_config.properties", key = "yaoka_right_one_control_switch", defaultValue = "true")
    private boolean controlSwitch;

    @QMapConfig(value = "pos_activity_config.properties", key = "dynamic_main_title_version_control_map", defaultValue = "60:60001592;80:80011324")
    public Map<String, Long> versionControlMap;

    @QMapConfig(value = "resource.properties", key = "hide_color_transparency", defaultValue = "A3")
    private static String hideColorTransparency;

    private static final String YAO_KA_LEFT_ONE = "yaoKaLeftOne";

    private static final String YAO_KA_LEFT_TWO = "yaoKaLeftTwo";

    private static final String YAO_KA_RIGHT_ONE = "yaoKaRightOne";

    private static final String YAO_KA_RIGHT_TWO = "yaoKaRightTwo";

    private static final String YAO_LEFT_GROUP_CODE = "yaoKaLeftGroupCode";

    private static final String YAO_RIGHT_GROUP_CODE = "yaoKaRightGroupCode";


    private static final String TEMPLATE_ID = "pp_home_special_offer";

    private static final int OLD_KING_KONG_RESOURCE_COUNT = 4;


    @Override
    public RenderResult adapter(UserRequestContext userRequestContext, ResourceGroupResult resourcePositionResult) {
        /**
         * 四大金刚返回结果为空
         */
        if (resourcePositionResult == null || CollectionUtils.isEmpty(resourcePositionResult.getResources())) {
            QMonitor.recordOne("sidajingang_result_is_null");
            log.error("四大金刚返回结果为空 userRequestContext:{}", JsonUtils.toJson(userRequestContext));
            return null;
        }

        /**
         * 四大金刚返回结果少于4个
         */
        if (resourcePositionResult.getResources().size() < OLD_KING_KONG_RESOURCE_COUNT) {
            QMonitor.recordOne("yaoka_count_error");
            log.error("四大金刚返回结果少于4个 userRequestContext:{}", JsonUtils.toJson(userRequestContext));
            return null;
        }

        // 获取客户端时间戳
        Cparam cParam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);

        String timeStamp = Optional.ofNullable(cParam)
                .map(c -> ClientTimeParseEnum.convertDate(c.getVid(), c.getKe()))
                .map(date -> String.valueOf(date.getTime()))
                .orElse(null);


        String vid = Optional.ofNullable(cParam)
                .filter(c -> StringUtils.isNotBlank(c.getVid()))
                .map(v -> v.getVid())
                .orElse(null);

        //资源位组左边组结果
        LeftCardVO leftCardVO = handleLeft(resourcePositionResult.getResources(), userRequestContext.getCParam(), userRequestContext.getBParam(), timeStamp, vid);
        //资源位组右边结果
        RightCardVO rightCardVO = handleRight(resourcePositionResult.getResources(), userRequestContext.getCParam(), userRequestContext.getBParam(), timeStamp, vid);

        LowPriceAreaDisplayCard lowPriceAreaDisplayCard = new LowPriceAreaDisplayCard();
        lowPriceAreaDisplayCard.setLowPriceArea(new LowPriceAreaDisplayCard.LowPriceAreaCard(leftCardVO, rightCardVO));

        if (validDisplayCard(lowPriceAreaDisplayCard)) {
            return new RenderResult(lowPriceAreaDisplayCard);
        }
        return null;
    }


    /**
     * 处理左边的卡片
     *
     * @return
     */
    private LeftCardVO handleLeft(List<ResourceResult> resources, String cParam, String bParam, String timeStamp, String vid) {
        List<ResourceResult> leftGroupResult = resources.stream().filter(s -> YAO_KA_LEFT_ONE.equals(s.getPosCode()) || YAO_KA_LEFT_TWO.equals(s.getPosCode())).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(leftGroupResult) || leftGroupResult.size() < 2) {
            QMonitor.recordOne("yaoka_left_group_result_missing");
            log.error("左资源位组数量缺失，resources={}", JsonUtils.toJson(resources));
            return null;
        }
        ResourcePositionDomain leftGroupTargetResourcePosition = resourceProcessService.findResourcePositionWithBackUp(YAO_LEFT_GROUP_CODE);
        if (leftGroupTargetResourcePosition == null) {
            QMonitor.recordOne("yaoka_left_group_is_null");
            log.error("左资源位组不存在，resources={} resourceGroupCode={}", JsonUtils.toJson(resources), YAO_LEFT_GROUP_CODE);
            return null;
        }
        LeftCardVO leftCardVO = new LeftCardVO();
        leftCardVO.setBgUrl(leftGroupTargetResourcePosition.getGroupBackImage());
        List<BaseOperationVO> itemList = Lists.newArrayList();
        leftGroupResult.stream().forEach(s -> {
            ResourceResult<FourGraphOneTextVo> result = s;
            itemList.add(processSingleResourceResult(result, cParam, bParam, timeStamp, vid));
        });
        leftCardVO.setItemList(itemList);
        return leftCardVO;
    }


    /**
     * 处理右边的卡片
     *
     * @return
     */
    private RightCardVO handleRight(List<ResourceResult> resources, String cParam, String bParam, String timeStamp, String vid) {
        ResourcePositionDomain rightGroupTargetResourcePosition = resourceProcessService.findResourcePositionWithBackUp(YAO_RIGHT_GROUP_CODE);
        if (rightGroupTargetResourcePosition == null) {
            QMonitor.recordOne("yaoka_left_group_result_missing");
            log.error("右资源位组不存在，resources={} resourceGroupCode={}", JsonUtils.toJson(resources), YAO_RIGHT_GROUP_CODE);
            return null;
        }
        RightCardVO rightCardVO = new RightCardVO();
        rightCardVO.setBgUrl(rightGroupTargetResourcePosition.getGroupBackImage());
        ResourceResult<FourGraphOneTextVo> rightOneResourceResult = (ResourceResult<FourGraphOneTextVo>) resources.stream().filter(s -> YAO_KA_RIGHT_ONE.equals(s.getPosCode())).findFirst().orElse(null);
        ResourceResult<FourGraphOneTextVo> rightTwoResourceResult = (ResourceResult<FourGraphOneTextVo>) resources.stream().filter(s -> YAO_KA_RIGHT_TWO.equals(s.getPosCode())).findFirst().orElse(null);
        if (Objects.isNull(rightOneResourceResult) || Objects.isNull(rightTwoResourceResult)) {
            QMonitor.recordOne("yaoka_right_group_result_missing");
            log.error("右资源位组数量缺失，resources={}", JsonUtils.toJson(resources));
            return null;
        }

        //处理右一
        BaseOperationVO baseOperationVO = processSingleResourceResult(rightOneResourceResult, cParam, bParam, timeStamp, vid);
        rightCardVO.setRightFirst(baseOperationVO);

        //右二
        CarouselImgVO carouselImgVO = processRightTwo(rightTwoResourceResult, timeStamp, vid);
        rightCardVO.setRightSecond(carouselImgVO);

        return rightCardVO;
    }


    /**
     * 处理单个资源位结果
     *
     * @param resourceResult
     * @return
     */
    private BaseOperationVO processSingleResourceResult(ResourceResult resourceResult, String cParam, String bParam, String timeStamp, String vid) {
        FourGraphOneTextVo fourGraphOneTextVo;
        if (resourceResult.getSourceMaterial().get(0) instanceof FourGraphOneTextVo) {
            fourGraphOneTextVo = (FourGraphOneTextVo) resourceResult.getSourceMaterial().get(0);
        } else {
            fourGraphOneTextVo = JsonUtils.fromJson(JsonUtils.toJson(resourceResult.getSourceMaterial().get(0)), FourGraphOneTextVo.class);
        }

        if (fourGraphOneTextVo == null) {
            QMonitor.recordOne("resource_result_transform_error");
            log.error("单个资源位结果转换失败，resourceResult={}", JsonUtils.toJson(resourceResult));
            return null;
        }

        String imageUrl = fourGraphOneTextVo.getImageUrl();
        String jumpUrl = fourGraphOneTextVo.getJumpUrl();
        String topTitleUrl = fourGraphOneTextVo.getTopTitleUrl();
        String shadowUrl = fourGraphOneTextVo.getHideUrl();
        String subTitle = fourGraphOneTextVo.getSubTitle();

        BaseOperationVO baseOperationVO = new BaseOperationVO();
        baseOperationVO.setSubTitle(fourGraphOneTextVo.getSubTitle());
        baseOperationVO.setTitleUrl(fourGraphOneTextVo.getMainTitleUrl());
        baseOperationVO.setTemplateId(TEMPLATE_ID);

        LowPriceImgCardVO lowPriceImgCardVO = new LowPriceImgCardVO(imageUrl, jumpUrl, topTitleUrl, shadowUrl, subTitle, null);
        lowPriceImgCardVO.setTimeStamp(timeStamp);
        baseOperationVO.setDataSource(lowPriceImgCardVO);

        String posCode = resourceResult.getPosCode();
        // 替换动态主标题url（版控处理：设备高于某些版本才能展示动态主标题）
        String titleUrl = replaceDynamicMainTitle(fourGraphOneTextVo.getMainTitleUrl(), fourGraphOneTextVo.getDynamicMainTitleUrl(), posCode, vid);
        baseOperationVO.setTitleUrl(titleUrl);

        //右一需要特殊处理
        boolean bucketCondition = YAO_KA_RIGHT_ONE.equals(posCode)
                && fourGraphOneTextVo != null
                && MapUtils.isNotEmpty(fourGraphOneTextVo.getAbTest())
                && fourGraphOneTextVo.getAbTest().get(yaoKaAbTestCode) != null
                && yaokaAbTestBuckets.contains(fourGraphOneTextVo.getAbTest().get(yaoKaAbTestCode));

        if (!bucketCondition) {
            return baseOperationVO;
        }

        if (controlSwitch) {
            List<ContentCardResp.CardItem> contentCard = contentCardDqInvoker.getContentCard(cParam, bParam);
            if (CollectionUtils.isNotEmpty(contentCard)) {
                ContentCardResp.CardItem firstCardItem = contentCard.get(0);
                lowPriceImgCardVO.setImgUrl(StringUtils.isBlank(firstCardItem.getCardImgUrl()) ? firstCardItem.getImgUrl() : firstCardItem.getCardImgUrl());
                String cardImgColor = firstCardItem.getCardImgColor();
                lowPriceImgCardVO.setTopShadowColors(hideColorTransform(StringUtils.isBlank(cardImgColor) ? firstCardItem.getImageColor() : cardImgColor));
                if (replaceSubTitle) {
                    baseOperationVO.setSubTitle(firstCardItem.getRankingListName());
                }
                lowPriceImgCardVO.setJumpUrl(firstCardItem.getScheme());
                lowPriceImgCardVO.setCity(firstCardItem.getCity());
            }
        } else if (StringUtils.isNotEmpty(fourGraphOneTextVo.getImageColor())) {
            lowPriceImgCardVO.setCity(fourGraphOneTextVo.getIntentionCity());
            lowPriceImgCardVO.setTopShadowColors(hideColorTransform(fourGraphOneTextVo.getImageColor()));
        }
        return baseOperationVO;
    }


    /**
     * 处理右二
     *
     * @param resourceResult
     * @param timeStamp
     * @param vid
     * @return
     */
    private CarouselImgVO processRightTwo(ResourceResult<FourGraphOneTextVo> resourceResult, String timeStamp, String vid) {
        List<?> fourGraphOneTextVos = resourceResult.getSourceMaterial();
        //右二开始
        CarouselImgVO carouselImgVO = new CarouselImgVO();
        List<BaseOperationVO> bannerList = new ArrayList<>();
        for (Object fourGraphOneTextVo : fourGraphOneTextVos) {
            FourGraphOneTextVo materialData;
            if (fourGraphOneTextVo instanceof FourGraphOneTextVo) {
                materialData = (FourGraphOneTextVo) resourceResult.getSourceMaterial().get(0);
            } else {
                materialData = JsonUtils.fromJson(JsonUtils.toJson(resourceResult.getSourceMaterial().get(0)), FourGraphOneTextVo.class);
            }
            String titleUrl = materialData.getMainTitleUrl();
            String subTitle = materialData.getSubTitle();
            String topTitleUrl = materialData.getTopTitleUrl();
            String imageUrl = materialData.getImageUrl();
            String jumpUrl = materialData.getJumpUrl();
            String shadowUrl = materialData.getHideUrl();
            List<String> shadowColors = null;
            LowPriceImgCardVO lowPriceImgCardVO = new LowPriceImgCardVO(imageUrl, jumpUrl, topTitleUrl, shadowUrl, subTitle, shadowColors);

            if (validSingleCard(lowPriceImgCardVO)) {
                BaseOperationVO baseOperationVO = new BaseOperationVO();
                baseOperationVO.setSubTitle(subTitle);
                baseOperationVO.setTitleUrl(titleUrl);
                baseOperationVO.setTemplateId(TEMPLATE_ID);
                lowPriceImgCardVO.setTimeStamp(timeStamp);
                baseOperationVO.setDataSource(lowPriceImgCardVO);
                bannerList.add(baseOperationVO);
            }
            // 替换动态主标题url（版控处理：设备高于某些版本才能展示动态主标题）
            String finalTitleUrl = replaceDynamicMainTitle(titleUrl, materialData.getDynamicMainTitleUrl(), YAO_KA_RIGHT_TWO, vid);
            carouselImgVO.setTitleUrl(finalTitleUrl);
        }
        carouselImgVO.setBanners(bannerList);
        return carouselImgVO;
    }


    private boolean validDisplayCard(LowPriceAreaDisplayCard lowPriceAreaDisplayCard) {
        if (Objects.isNull(lowPriceAreaDisplayCard)
                || Objects.isNull(lowPriceAreaDisplayCard.getLowPriceArea())
                || Objects.isNull(lowPriceAreaDisplayCard.getLowPriceArea().getLeftCard())
                || Objects.isNull(lowPriceAreaDisplayCard.getLowPriceArea().getRightCard())
                || StringUtils.isBlank(lowPriceAreaDisplayCard.getLowPriceArea().getLeftCard().getBgUrl())
                || StringUtils.isBlank(lowPriceAreaDisplayCard.getLowPriceArea().getRightCard().getBgUrl())
                || CollectionUtils.isEmpty(lowPriceAreaDisplayCard.getLowPriceArea().getLeftCard().getItemList())
                || lowPriceAreaDisplayCard.getLowPriceArea().getLeftCard().getItemList().size() != 2
                || Objects.isNull(lowPriceAreaDisplayCard.getLowPriceArea().getRightCard().getRightFirst())
                || CollectionUtils.isEmpty(lowPriceAreaDisplayCard.getLowPriceArea().getRightCard().getRightSecond().getBanners())) {
            return false;
        } else {
            for (BaseOperationVO baseOperationVO : lowPriceAreaDisplayCard.getLowPriceArea().getLeftCard().getItemList()) {
                if (StringUtils.isBlank(baseOperationVO.getTitleUrl())) {
                    return false;
                }
            }
        }
        return true;
    }


    public static List<String> hideColorTransform(String hideColor) {
        if (StringUtils.isBlank(hideColor)) {
            return null;
        }
        String low = StringUtils.join(hideColor, "FF");
        String middle = StringUtils.join(hideColor, hideColorTransparency);
        String high = StringUtils.join(hideColor, "00");
        return Lists.newArrayList(low, middle, high);
    }


    private boolean validSingleCard(LowPriceImgCardVO lowPriceImgCardVO) {
        if (StringUtils.isAnyBlank(lowPriceImgCardVO.getSubTitle(), lowPriceImgCardVO.getJumpUrl(), lowPriceImgCardVO.getImgUrl(), lowPriceImgCardVO.getTopTitleUrl())) {
            return false;
        }
        return true;
    }


    /**
     * 替换动态主标题url（版控处理：设备高于某些版本才能展示动态主标题）
     */
    public String replaceDynamicMainTitle(String mainTitleUrl, String dynamicMainTitleUrl, String positionCode, String vid) {
        try {
            // 判空过滤
            if (StringUtils.isEmpty(dynamicMainTitleUrl)) {
                QMonitor.recordOne("replace_dynamic_main_title_param_empty", ImmutableMap.of("positionCode", positionCode));
                return mainTitleUrl;
            }
            if (StringUtils.isBlank(vid)) {
                QMonitor.recordOne("replace_dynamic_main_title_vid_empty", ImmutableMap.of("positionCode", positionCode));
                return mainTitleUrl;
            }
            // 版控处理：设备高于某些版本才能展示动态主标题
            if (Long.parseLong(vid) >= versionControlMap.get(vid.substring(0, 2))) {
                log.info("replace_dynamic_main_title_success,vid={}, positionCode={}, replaceBefore={}, replaceAfter={}", vid, positionCode, mainTitleUrl, dynamicMainTitleUrl);
                QMonitor.recordOne("replace_dynamic_main_title_success", ImmutableMap.of("positionCode", positionCode));
                return dynamicMainTitleUrl;
            }
        } catch (Exception e) {
            log.error("replace_dynamic_main_title_error, positionCode={}, mainTitleUrl={}, dynamicMainTitleUrl={}", positionCode, mainTitleUrl, dynamicMainTitleUrl, e);
            QMonitor.recordOne("replace_dynamic_main_title_error", ImmutableMap.of("positionCode", positionCode));
        }
        return mainTitleUrl;
    }


}
