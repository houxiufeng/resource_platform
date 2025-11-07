package com.qunar.marketing.resource.platform.position.render;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CouponCenterDqInvoker;
import com.qunar.marketing.resource.platform.api.invoker.CouponGrantQueryDqInvoker;
import com.qunar.marketing.resource.platform.api.invoker.ResourcePerceptionCouponDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.CouponChannelEnum;
import com.qunar.marketing.resource.platform.common.enums.CouponTerminalEnum;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.invoker.CouponInvoker;
import com.qunar.marketing.resource.platform.common.model.AppletBizCouponInfo;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.DisplayTypeEnum;
import com.qunar.marketing.resource.platform.position.enums.PutInEnum;
import com.qunar.marketing.resource.platform.position.enums.ValidatorEnum;
import com.qunar.marketing.resource.platform.position.model.Schema;
import com.qunar.marketing.resource.platform.position.model.TimePeriodContent;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.beans.factory.InitializingBean;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.*;
import static com.qunar.marketing.resource.platform.common.enums.CouponQueryTypeEnum.MARKET_COUPON;
import static com.qunar.marketing.resource.platform.position.engine.impl.PositionDeliveryProcessorImpl.filterFishSources;
import static com.qunar.marketing.resource.platform.position.engine.impl.PositionDeliveryProcessorImpl.resourcePerceptionCouponSources;
import static com.qunar.marketing.resource.platform.position.service.ActivityService.checkNotFilterField;

@Slf4j
public abstract class AbstractStaticContentRender<T extends ContentCommonConfigVo> implements StaticContentRender<T>, InitializingBean {
    @Resource
    private CouponInvoker couponInvoker;
    @Resource
    private CouponCenterDqInvoker couponCenterDqInvoker;
    @Resource
    private CouponGrantQueryDqInvoker couponGrantQueryDqInvoker;
    @Resource
    private ResourcePerceptionCouponDqInvoker resourcePerceptionCouponDqInvoker;
    private static final Map<String, AbstractStaticContentRender> rendersMap = new ConcurrentHashMap<>();

    @Override
    public void afterPropertiesSet() throws Exception {
        if (rendersMap.containsKey(this.getTypeCode())) {
            throw new RuntimeException("静态内容渲染器重复注册");
        }
        rendersMap.put(this.getTypeCode(), this);
    }

    @Override
    public String checkMngContentConfig(String displayType, Schema schema, JSONArray jr) {
        DisplayTypeEnum displayTypeEnum = DisplayTypeEnum.getEnumByCode(displayType);
        Set<String> fieldsSet = schema.getFields().stream().map(Schema.Field::getName).collect(Collectors.toSet());
        for (int i = 0; i < jr.size(); i++) {
            JSONObject jsonObject = jr.getJSONObject(i);
            //模型改变后，可能会有老的字段被前端带过来，这时候需要过滤掉这些没用的老字段，否则会被存入数据库中
            jsonObject.entrySet().removeIf(entry -> !fieldsSet.contains(entry.getKey()) && !checkNotFilterField.contains(entry.getKey()));
            for (Schema.Field field : schema.getFields()) {
                //hide:true 隐藏字段不校验, 因为前端没有把这个字段传过来
                if (Objects.equals(field.getHide(), Boolean.TRUE)) {
                    continue;
                }
                if (field.getRequired() && StringUtils.isBlank(jsonObject.getString(field.getName()))) {
                    return "字段" + field.getName() + "不能为空";
                }
                if (StringUtils.isNotBlank(field.getValidate())) {
                    Pair<Boolean, String> pass = ValidatorEnum.checkData(jsonObject, field.getName(), field.getValidate());
                    if (!pass.getLeft()) {
                        return "字段" + field.getName() + pass.getRight();
                    }
                }
            }

            if (displayTypeEnum == DisplayTypeEnum.END_INTER && StringUtils.isBlank(jsonObject.getString("couponCode"))) {
                return "couponCode不能为空";
            } else if (displayTypeEnum == DisplayTypeEnum.FRONT_INTER && StringUtils.isBlank(jsonObject.getString("frontCouponUrl"))) {
                return "frontCouponUrl不能为空";
            }
        }
        return null;
    }

    public static AbstractStaticContentRender getRenderByCode(String code) {
        return rendersMap.get(code);
    }

    @Override
    public List<JSONObject> buildDatas(String staticConfigContent) {
        return JsonUtils.fromJson(staticConfigContent, JsonUtils.buildCollectionType(List.class, JSONObject.class));
    }

    @Override
    public JSONObject buildData(String staticConfigContent) {
        return JsonUtils.fromJson(staticConfigContent, JSONObject.class);
    }

    public ResourceResult render(List<JSONObject> t, ResourcePositionDomain resourcePositionDomain, UserRequestContext userRequestContext, PositionStrategyContext.ResultInfo resultInfo) throws ServiceException {
        // 构建返回对象
        ResourceResult renderResult = new ResourceResult();
        renderResult.setType(CardTypeEnum.RESOURCE);
        renderResult.setBackUp(false);
        // 命中兜底
        if (resultInfo == null) {
            renderResult.setSourceMaterial(t);
            return renderResult;
        }
        // 给自动化投放的素材跳转链接加，&resourceCoe=端+code码，用于统计不同素材跳转同意落地页的情况
        if (resultInfo.getFinalStrategyHistoryDomain() != null && PutInEnum.AUTO.getCode().equals(resultInfo.getFinalActivityHistoryDomain().getAutomatic())) {
            t.forEach(s -> s.put("jumpUrl", s.getString("jumpUrl") + "&resourceCode=" + resourcePositionDomain.getCode()));
        }
        // 登录弹窗
        if (resultInfo.getIsLoginPop() != null && resultInfo.getIsLoginPop()) {
            renderResult.setType(CardTypeEnum.LOGIN);
            renderResult.setSourceMaterial(t);
            return renderResult;
        }
        // 普通资源位
        this.coupon(t, userRequestContext, resultInfo, renderResult);

        // 过滤不在有效期的素材
        t = t.stream().filter(item -> {
            String json = JsonUtils.getJsonByJSON(item, SHOW_TIME_CONFIG);
            TimePeriodContent content = JsonUtils.fromJson(json, TimePeriodContent.class);
            if (content == null || !content.isTimePeriodSwitch()) {
                return true;
            }
            boolean hitDate = content.getDateType().hit(content);
            boolean hitTime = content.getTimeType().hit(content);
            return hitDate && hitTime;
        }).peek(item -> item.remove(SHOW_TIME_CONFIG)).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(t)) {
            log.error("filter_valid_material_empty_error, code={}", resourcePositionDomain.getCode());
            QMonitor.recordOne("filter_valid_material_empty_error");
            return null;
        }

        renderResult.setSourceMaterial(t);
        return renderResult;
    }

    void coupon(List<JSONObject> tList, UserRequestContext userRequestContext, PositionStrategyContext.ResultInfo resultInfo, ResourceResult renderResult) throws ServiceException {
        for (JSONObject t : tList) {
            String couponCode = t.getString("couponCode");
            if (StringUtils.isBlank(couponCode)) {
                continue;
            }
            CouponData couponData;
            renderResult.setType(CardTypeEnum.GIFT);
            String identityEnum = resultInfo.getIdentityEnums().get(0);
            if (couponCode.equals(APPLET_COUPON_CENTER)) {
                // 微信代金券中心查券
                couponData = queryCouponCenter(userRequestContext);
            } else if (identityEnum != null && filterFishSources.contains(couponCode)) {
                // 需过滤鱼池的source
                couponData = couponGrantQueryDqInvoker.grantQueryCoupon(userRequestContext.getUserName(), identityEnum, CouponTerminalEnum.WECHAT, CouponChannelEnum.COUPON);
            } else if (identityEnum != null && resourcePerceptionCouponSources.contains(couponCode)) {
                // 资源位流程感知查发券
                couponData = resourcePerceptionCouponDqInvoker.queryGrantPerceptionCoupon(userRequestContext.getUserName(), userRequestContext.getActivityId(), userRequestContext.getBiz(), userRequestContext.getCParam(), MARKET_COUPON.getCode());
                renderResult.setType(CardTypeEnum.NEW_USER_GIFT);
            } else {
                // 市场查券
                couponData = couponInvoker.grantCouponBySource(userRequestContext.getUserName(), couponCode, "MARKET", "ziyuanwei", resultInfo.getIdentityEnums());
            }
            if (couponData == null || CollectionUtils.isEmpty(couponData.getSuccess())) {
                throw new ServiceException(ErrorEnum.GRANT_COUPON_ERROR.getCode(), ErrorEnum.GRANT_COUPON_ERROR.getMessage());
            }
            t.put("couponData", couponData);
        }
    }

    public CouponData queryCouponCenter(UserRequestContext userRequestContext) {
        // 接口调用
        String biz = userRequestContext.getBiz();
        String userId = userRequestContext.getUserId();
        AppletBizCouponInfo appletCouponByBiz = couponCenterDqInvoker.getAppletCouponByBiz(biz, userId);
        if (appletCouponByBiz == null) {
            log.error("get_applet_coupon_info_is_null, userId:{}", userId);
            QMonitor.recordOne("get_applet_coupon_info_is_null");
            return null;
        }
        // 对象转换
        CouponData couponData = new CouponData();
        List<AvailableCoupon> collect = appletCouponByBiz.getCouponList().stream().map(item -> {
            AvailableCoupon availableCoupon = new AvailableCoupon();
            availableCoupon.setCouponName(item.getCouponName());
            availableCoupon.setCouponValue(item.getCouponValue());
            availableCoupon.setCouponCondition(item.getDesc());
            return availableCoupon;
        }).collect(Collectors.toList());
        couponData.setSuccess(collect);
        return couponData;
    }

}

