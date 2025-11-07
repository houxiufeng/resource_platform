package com.qunar.marketing.resource.platform.position.service;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.api.CompletableFutureTemplate;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.ContentCardDqInvoker;
import com.qunar.marketing.resource.platform.common.model.ContentCardResp;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.util.JsonDiffUtils;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.yaoka.*;
import com.qunar.marketing.resource.platform.position.model.vo.FourGraphOneTextVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import com.qunar.marketing.resource.platform.position.render.RenderResult;
import com.qunar.marketing.resource.platform.utils.GobrsUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * @author yunhe.wei
 */
@Service
@Slf4j
public class SidajingangProtocolConversionService implements ProtocolConversionService {

    @Autowired
    private ResourcePositionService positionService;

    @Autowired
    private GobrsFacade gobrsFacade;
    @Resource
    private ClientDeliveryManager clientDeliveryManager;

    @Resource
    private ResourcePositionService resourcePositionService;
    @Resource
    private ContentCardDqInvoker contentCardDqInvoker;

    @Resource
    private OldKingkongProtocolConversionService oldKingkongProtocolConversionService;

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
    private static final String YAO_KA_POS_CODE = "yaokaposcode";

    private static final String YAO_KA_LEFT_ONE = "yaoKaLeftOne";

    private static final String YAO_KA_LEFT_TWO = "yaoKaLeftTwo";

    private static final String YAO_KA_RIGHT_ONE = "yaoKaRightOne";

    private static final String YAO_KA_RIGHT_TWO = "yaoKaRightTwo";

    private static final String YAO_LEFT_GROUP_CODE = "yaoKaLeftGroupCode";

    private static final String YAO_RIGHT_GROUP_CODE = "yaoKaRightGroupCode";


    private static final String TEMPLATE_ID = "pp_home_special_offer";

    @QMapConfig(value = "position.properties", key = "sidajingang_switch", defaultValue = "false")
    private boolean sidajingangSwitch;

    @Resource(name = "commonExecutor")
    private Executor commonExecutor;

    @Override
    public Object protocolConversion(UserRequestContext userRequestContext) {
        RenderResult renderResult = yaoKaGroupSubmit(userRequestContext);
        CompletableFuture.runAsync(() -> diff(renderResult, userRequestContext), commonExecutor);
        return renderResult;
    }

    private void diff(RenderResult renderResult, UserRequestContext userRequestContext) {
        try {
            QMonitor.recordOne("sidajingang_diff_start");
            if (!sidajingangSwitch) {
                return;
            }
            RenderResult result = oldKingkongProtocolConversionService.protocolConversion(userRequestContext);
            Pair<Boolean, String> diff = JsonDiffUtils.diff(renderResult, result);
            if (!diff.getLeft()) {
                QMonitor.recordOne("sidajingang_result_not_match");
                return;
            }
            QMonitor.recordOne("sidajingang_result_match");
        } catch (ServiceException e) {
            QMonitor.recordOne("sidajingang_new_version_error");
            log.error("四大金刚新逻辑获取发生异常", e);
        } catch (Exception e) {
            log.error("四大金刚diff 发生异常，renderResult={}，userRequestContext={}", JsonUtils.toJson(renderResult), JsonUtils.toJson(userRequestContext), e);
            QMonitor.recordOne("sidajingang_diff_error");
        }
    }

    private RenderResult yaoKaGroupSubmit(UserRequestContext userRequestContext) {
        //查询腰卡
        ResourcePositionDomain leftGroupTargetResourcePosition = positionService.findResourcePositionWithBackUp(YAO_LEFT_GROUP_CODE);
        Map<String, CompletableFuture<ResourceGroupResult>> leftYaoKaGroupSubmit = yaoKaRealSubmit(leftGroupTargetResourcePosition, userRequestContext);

        ResourcePositionDomain rightGroupTargetResourcePosition = positionService.findResourcePositionWithBackUp(YAO_RIGHT_GROUP_CODE);
        Map<String, CompletableFuture<ResourceGroupResult>> rightYaoKaGroupSubmit = yaoKaRealSubmit(rightGroupTargetResourcePosition, userRequestContext);

        LeftCardVO leftCardVO = new LeftCardVO();
        RightCardVO rightCardVO = new RightCardVO();

        leftCardVO.setBgUrl(leftGroupTargetResourcePosition.getGroupBackImage());
        rightCardVO.setBgUrl(rightGroupTargetResourcePosition.getGroupBackImage());

        ResourceResult<FourGraphOneTextVo> leftOneResult = null;
        ResourceResult<FourGraphOneTextVo> leftTwoResult = null;
        ResourceResult<FourGraphOneTextVo> rightOneResult = null;
        List<FourGraphOneTextVo> four = null;
        try {
            ResourceGroupResult resourceGroupResult = leftYaoKaGroupSubmit.get(YAO_KA_LEFT_ONE).get(groupPositionCommonSubmitFutureTimeoutMill, TimeUnit.MILLISECONDS);
            if (resourceGroupResult != null && CollectionUtils.isNotEmpty(resourceGroupResult.getResources())) {
                leftOneResult = (ResourceResult<FourGraphOneTextVo>) resourceGroupResult.getResources().get(0);
            }
            ResourceGroupResult leftTwoResourceGroupResult = leftYaoKaGroupSubmit.get(YAO_KA_LEFT_TWO).get(groupPositionCommonSubmitFutureTimeoutMill, TimeUnit.MILLISECONDS);
            if (leftTwoResourceGroupResult != null && CollectionUtils.isNotEmpty(leftTwoResourceGroupResult.getResources())) {
                leftTwoResult = (ResourceResult<FourGraphOneTextVo>) leftTwoResourceGroupResult.getResources().get(0);
            }

            ResourceGroupResult rightOneResourceGroupResult = rightYaoKaGroupSubmit.get(YAO_KA_RIGHT_ONE).get(groupPositionCommonSubmitFutureTimeoutMill, TimeUnit.MILLISECONDS);
            if (rightOneResourceGroupResult != null && CollectionUtils.isNotEmpty(rightOneResourceGroupResult.getResources())) {
                rightOneResult = (ResourceResult<FourGraphOneTextVo>) rightOneResourceGroupResult.getResources().get(0);
            }
            ResourceGroupResult fourResourceGroupResult = rightYaoKaGroupSubmit.get(YAO_KA_RIGHT_TWO).get(groupPositionCommonSubmitFutureTimeoutMill, TimeUnit.MILLISECONDS);
            if (fourResourceGroupResult != null && CollectionUtils.isNotEmpty(fourResourceGroupResult.getResources())) {
                ResourceResult<FourGraphOneTextVo> result = (ResourceResult<FourGraphOneTextVo>) fourResourceGroupResult.getResources().get(0);
                four = Lists.newArrayList((List<FourGraphOneTextVo>) result.getSourceMaterial());
            }

        } catch (Throwable e) {
            log.error("sidajingang_position_future_get_error userRequestContext:{}", JsonUtils.toJson(userRequestContext), e);
            QMonitor.recordOne("sidajingang_position_future_get_error");
        }

        log.info("用户:{},获取到的资源数据leftOneResult:{},leftTwoResult:{},rightOneResult:{},four:{}",
                userRequestContext.getUserName(), JsonUtils.toJson(leftOneResult), JsonUtils.toJson(leftTwoResult), JsonUtils.toJson(rightOneResult), JsonUtils.toJson(four));

        // 如果四个资源位只要有一个为空就不会返回
        if (leftOneResult == null || leftTwoResult == null || rightOneResult == null || CollectionUtils.isEmpty(four)) {
            QMonitor.recordOne("yaoka_count_error");
            log.info("四大金刚资源位，获取到的资源素材少于4个模块");
            return null;
        }

        List<BaseOperationVO> itemList = new ArrayList<>();

        // 获取客户端时间戳
        Pair<String, String> uidAndTimeStamp = resourcePositionService.getUidAndTimeStamp(userRequestContext.getCParam());
        String timeStamp = Objects.nonNull(uidAndTimeStamp) ? uidAndTimeStamp.getRight() : StringUtils.EMPTY;

        processRenderResult(leftOneResult, YAO_KA_LEFT_ONE, itemList, leftCardVO, rightCardVO, userRequestContext, timeStamp);
        processRenderResult(leftTwoResult, YAO_KA_LEFT_TWO, itemList, leftCardVO, rightCardVO, userRequestContext, timeStamp);
        processRenderResult(rightOneResult, YAO_KA_RIGHT_ONE, itemList, leftCardVO, rightCardVO, userRequestContext, timeStamp);


        //右二开始
        CarouselImgVO carouselImgVO = new CarouselImgVO();
        List<BaseOperationVO> bannerList = new ArrayList<>();
        for (FourGraphOneTextVo materialData : four) {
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
            String finalTitleUrl = replaceDynamicMainTitle(titleUrl, materialData.getDynamicMainTitleUrl(), YAO_KA_RIGHT_TWO, userRequestContext);
            carouselImgVO.setTitleUrl(finalTitleUrl);
        }
        carouselImgVO.setBanners(bannerList);
        rightCardVO.setRightSecond(carouselImgVO);
        //右二结束

        //总
        leftCardVO.setItemList(itemList);
        LowPriceAreaDisplayCard lowPriceAreaDisplayCard = new LowPriceAreaDisplayCard();
        lowPriceAreaDisplayCard.setLowPriceArea(new LowPriceAreaDisplayCard.LowPriceAreaCard(leftCardVO, rightCardVO));

        if (validDisplayCard(lowPriceAreaDisplayCard)) {
            return new RenderResult(lowPriceAreaDisplayCard);
        }
        return null;
    }

    private boolean validDisplayCard(LowPriceAreaDisplayCard lowPriceAreaDisplayCard) {
        if (Objects.isNull(lowPriceAreaDisplayCard) || Objects.isNull(lowPriceAreaDisplayCard.getLowPriceArea()) || Objects.isNull(lowPriceAreaDisplayCard.getLowPriceArea().getLeftCard()) || Objects.isNull(lowPriceAreaDisplayCard.getLowPriceArea().getRightCard()) || org.apache.commons.lang3.StringUtils.isBlank(lowPriceAreaDisplayCard.getLowPriceArea().getLeftCard().getBgUrl()) || org.apache.commons.lang3.StringUtils.isBlank(lowPriceAreaDisplayCard.getLowPriceArea().getRightCard().getBgUrl()) || CollectionUtils.isEmpty(lowPriceAreaDisplayCard.getLowPriceArea().getLeftCard().getItemList()) || lowPriceAreaDisplayCard.getLowPriceArea().getLeftCard().getItemList().size() != 2 || Objects.isNull(lowPriceAreaDisplayCard.getLowPriceArea().getRightCard().getRightFirst()) || CollectionUtils.isEmpty(lowPriceAreaDisplayCard.getLowPriceArea().getRightCard().getRightSecond().getBanners())) {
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


    public void processRenderResult(ResourceResult<FourGraphOneTextVo> renderResult, String posCode, List<BaseOperationVO> itemList, LeftCardVO leftCardVO, RightCardVO rightCardVO, UserRequestContext userRequestContext, String timeStamp) {

        FourGraphOneTextVo fourImageOneTitleRender;
        if (renderResult.getSourceMaterial().get(0) instanceof FourGraphOneTextVo) {
            fourImageOneTitleRender = (FourGraphOneTextVo) renderResult.getSourceMaterial().get(0);
        } else {
            fourImageOneTitleRender = JsonUtils.fromJson(JsonUtils.toJson(renderResult.getSourceMaterial().get(0)), FourGraphOneTextVo.class);
        }
        String imageUrl = fourImageOneTitleRender.getImageUrl();
        String jumpUrl = fourImageOneTitleRender.getJumpUrl();
        String topTitleUrl = fourImageOneTitleRender.getTopTitleUrl();
        String shadowUrl = fourImageOneTitleRender.getHideUrl();
        String subTitle = fourImageOneTitleRender.getSubTitle();
        List<String> shadowColors = null;
        String city = null;

        // 当前客户所属的桶
        boolean bucketCondition = YAO_KA_RIGHT_ONE.equals(posCode)
                && fourImageOneTitleRender != null
                && MapUtils.isNotEmpty(fourImageOneTitleRender.getAbTest())
                && fourImageOneTitleRender.getAbTest().get(yaoKaAbTestCode) != null
                && yaokaAbTestBuckets.contains(fourImageOneTitleRender.getAbTest().get(yaoKaAbTestCode));

        // 命中右一资源位的实验桶
        if (bucketCondition) {
            if (controlSwitch) {
                List<ContentCardResp.CardItem> contentCard = contentCardDqInvoker.getContentCard(userRequestContext.getCParam(), userRequestContext.getBParam());
                if (CollectionUtils.isNotEmpty(contentCard)) {
                    ContentCardResp.CardItem firstCardItem = contentCard.get(0);
                    String cardImgUlr = firstCardItem.getCardImgUrl();
                    imageUrl = StringUtils.isBlank(cardImgUlr) ? firstCardItem.getImgUrl() : cardImgUlr;
                    String cardImgColor = firstCardItem.getCardImgColor();
                    shadowColors = hideColorTransform(StringUtils.isBlank(cardImgColor) ? firstCardItem.getImageColor() : cardImgColor);
                    if (replaceSubTitle) {
                        subTitle = firstCardItem.getRankingListName();
                    }
                    jumpUrl = firstCardItem.getScheme();
                    city = firstCardItem.getCity();
                }
            } else if (StringUtils.isNotEmpty(fourImageOneTitleRender.getImageColor())) {
                city = fourImageOneTitleRender.getIntentionCity();
                shadowColors = hideColorTransform(fourImageOneTitleRender.getImageColor());
            }
        }

        BaseOperationVO baseOperationVO = new BaseOperationVO();
        baseOperationVO.setSubTitle(subTitle);
        baseOperationVO.setTitleUrl(fourImageOneTitleRender.getMainTitleUrl());
        baseOperationVO.setTemplateId(TEMPLATE_ID);

        LowPriceImgCardVO lowPriceImgCardVO = new LowPriceImgCardVO(imageUrl, jumpUrl, topTitleUrl, shadowUrl, subTitle, shadowColors);

        lowPriceImgCardVO.setTimeStamp(timeStamp);
        baseOperationVO.setDataSource(lowPriceImgCardVO);

        // 替换动态主标题url（版控处理：设备高于某些版本才能展示动态主标题）
        String titleUrl = replaceDynamicMainTitle(fourImageOneTitleRender.getMainTitleUrl(), fourImageOneTitleRender.getDynamicMainTitleUrl(), posCode, userRequestContext);
        baseOperationVO.setTitleUrl(titleUrl);

        if (YAO_KA_LEFT_ONE.equals(posCode) || YAO_KA_LEFT_TWO.equals(posCode)) {
            itemList.add(baseOperationVO);
        }
        if (YAO_KA_RIGHT_ONE.equals(posCode)) {
            lowPriceImgCardVO.setCity(city);
            baseOperationVO.setDataSource(lowPriceImgCardVO);
            rightCardVO.setRightFirst(baseOperationVO);
        }
    }

    public static List<String> hideColorTransform(String hideColor) {
        if (StringUtils.isBlank(hideColor)) {
            return null;
        }
        String low = org.apache.commons.lang3.StringUtils.join(hideColor, "FF");
        String middle = org.apache.commons.lang3.StringUtils.join(hideColor, hideColorTransparency);
        String high = org.apache.commons.lang3.StringUtils.join(hideColor, "00");
        return Lists.newArrayList(low, middle, high);
    }

    private boolean validSingleCard(LowPriceImgCardVO lowPriceImgCardVO) {
        if (StringUtils.isBlank(lowPriceImgCardVO.getSubTitle()) || StringUtils.isBlank(lowPriceImgCardVO.getJumpUrl()) || StringUtils.isBlank(lowPriceImgCardVO.getImgUrl()) || StringUtils.isBlank(lowPriceImgCardVO.getTopTitleUrl())) {
            return false;
        }
        return true;
    }


    private Map<String, CompletableFuture<ResourceGroupResult>> yaoKaRealSubmit(ResourcePositionDomain targetResourcePosition, UserRequestContext userRequestContext) {
        List<String> posResourceCodes = Lists.newArrayList(targetResourcePosition.getGroupResourceCodes().split(","));

        Map<String, CompletableFuture<ResourceGroupResult>> futureWrappers = new HashMap<>();
        String groupPosThreadPoolName = GobrsUtil.getGroupPositionThreadPoolName(targetResourcePosition.getCode());
        //获取组资源位线程池- 有界队列、不存在则创建
        ExecutorService groupPositionThreadPool = gobrsFacade.getOrCreateResourcePositionThreadPool(groupPosThreadPoolName);
        for (String poscode : posResourceCodes) {

            //每个资源位单独提交
            CompletableFuture<ResourceGroupResult> resourceGroupResultCompletableFuture = CompletableFutureTemplate.orTimeout(CompletableFuture.supplyAsync(() -> {
                try {
                    return getCommonRenderResult(userRequestContext, poscode);
                } catch (ServiceException serviceException) {
                    QMonitor.recordOne("sidajingang_get_error");
                    log.error("sidajingang_get_error userRequestContext:{}", JsonUtils.toJson(userRequestContext));
                    return null;
                }
            }, groupPositionThreadPool), Duration.ofMillis(groupPositionCommonSubmitFutureTimeoutMill));
            //CompletableFuture<RenderResult> renderResultCompletableFuture1 = CompletableFutureTemplate.orTimeout(CompletableFuture.supplyAsync(() -> getCommonRenderResult(userRequestContext, poscode), groupPositionThreadPool), Duration.ofMillis(groupPositionCommonSubmitFutureTimeoutMill));
            futureWrappers.put(poscode, resourceGroupResultCompletableFuture);
        }
        return futureWrappers;
    }

    public ResourceGroupResult getCommonRenderResult(UserRequestContext userRequestContext, String posCode) throws ServiceException {
        UserRequestContext context = new UserRequestContext();
        BeanUtils.copyProperties(userRequestContext, context);
        context.setResourcePosCode(posCode);
        return clientDeliveryManager.getResourceGroupResult(context);
    }


    /**
     * 替换动态主标题url（版控处理：设备高于某些版本才能展示动态主标题）
     */
    public String replaceDynamicMainTitle(String mainTitleUrl, String dynamicMainTitleUrl, String positionCode, UserRequestContext userRequestContext) {
        try {
            // 判空过滤
            if (StringUtils.isEmpty(dynamicMainTitleUrl)) {
                QMonitor.recordOne("replace_dynamic_main_title_param_empty", ImmutableMap.of("positionCode", positionCode));
                return mainTitleUrl;
            }
            // 解析vid
            Cparam cParam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);
            if (Objects.isNull(cParam) || StringUtils.isEmpty(cParam.getVid())) {
                QMonitor.recordOne("replace_dynamic_main_title_vid_empty", ImmutableMap.of("positionCode", positionCode));
                return mainTitleUrl;
            }
            // 版控处理：设备高于某些版本才能展示动态主标题
            if (Long.parseLong(cParam.getVid()) >= versionControlMap.get(cParam.getVid().substring(0, 2))) {
                log.info("replace_dynamic_main_title_success, userName={}, uid={}, vid={}, positionCode={}, replaceBefore={}, replaceAfter={}", userRequestContext.getUserName(), cParam.getUid(), cParam.getVid(), positionCode, mainTitleUrl, dynamicMainTitleUrl);
                QMonitor.recordOne("replace_dynamic_main_title_success", ImmutableMap.of("positionCode", positionCode));
                return dynamicMainTitleUrl;
            }
        } catch (Exception e) {
            log.error("replace_dynamic_main_title_error, positionCode={}, mainTitleUrl={}, dynamicMainTitleUrl={}, userRequestContext={}", positionCode, mainTitleUrl, dynamicMainTitleUrl, JsonUtils.toJson(userRequestContext), e);
            QMonitor.recordOne("replace_dynamic_main_title_error", ImmutableMap.of("positionCode", positionCode));
        }
        return mainTitleUrl;
    }


}
