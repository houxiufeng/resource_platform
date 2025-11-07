package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.google.common.collect.ImmutableMap;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.DefaultCouponAwareDqInvoker;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.engine.enums.AmountTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.annotation.Resource;

import lombok.extern.slf4j.Slf4j;
import qunar.tc.qconfig.client.spring.QMapConfig;

/**
 * @author leileil.zhang
 * @Description 默发券金额副标题 替换
 */
@Slf4j
@Service("DefaultCouponSubTitleReplacer")
public class DefaultCouponSubTitleReplacer extends AbstractReplacer {

    @Resource
    private DefaultCouponAwareDqInvoker defaultCouponAwareDqInvoker;

    /**
     * 券金额下限
     */
    @QMapConfig(value = "invoker.properties", key = "default_coupon_replace_max_amount", defaultValue = "1")
    public static Integer minAmount;

    /**
     * 券金额上限
     */
    @QMapConfig(value = "invoker.properties", key = "default_coupon_replace_min_amount", defaultValue = "99")
    public static Integer maxAmount;

    @QMapConfig(value = "resource.properties", key = "default_coupon_replace_biz_name_map", defaultValue = "FLIGHT:机票;INTERNATIONAL_FLIGHT:国机;HOTEL:酒店;I_HOTEL:国酒;TRAIN:火车;TRAIN_NEW:火车;TICKET:门票")
    public static Map<String, String> bizMap;

    @QMapConfig(value = "resource.properties", key = "default_coupon_amount_replace_template", defaultValue = "%s%s元")
    public static String amountReplace;

    @QMapConfig(value = "resource.properties", key = "default_coupon_discount_replace_template", defaultValue = "%s%s折")
    public static String discountReplace;

    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        String activityCode = replaceRequest.getActionContext().getStrategyConfig().getActivityCode();
        UserRequestContext reqContext = replaceRequest.getActionContext().getReqContext();
        String userName = reqContext.getUserName();
        List<AvailableCoupon> coupons = defaultCouponAwareDqInvoker.getCoupons(userName);
        if (CollectionUtils.isEmpty(coupons)) {
            QMonitor.recordOne("default_coupon_replace_strategy_coupon_empty", ImmutableMap.of("activityCode", activityCode));
            return fieldResultMap;
        }
        //获取范围内的金额券
        List<AvailableCoupon> amountCoupons = getAmountCoupons(coupons);
        if (CollectionUtils.isNotEmpty(amountCoupons)) {
            AvailableCoupon availableCoupon = amountCoupons.get(0);
            String biz = availableCoupon.getBiz();
            String bizName = bizMap.get(biz);
            if (StringUtils.isNotBlank(bizName)) {
                String number = availableCoupon.getCouponValue().getNumber();
                int flooredNumber = (int) Math.floor(Double.parseDouble(number));
                String text = String.format(amountReplace, bizName, flooredNumber);
                fieldResultMap.put(FieldConstant.COPY_WRITING, text);
                QMonitor.recordOne("default_coupon_replace_strategy_replace_amount_success");
                return fieldResultMap;
            }
        }
        //获取折扣券
        List<AvailableCoupon> discountCoupons = getDiscountCoupons(coupons);
        if (CollectionUtils.isNotEmpty(discountCoupons)) {
            AvailableCoupon availableCoupon = discountCoupons.get(0);
            String biz = availableCoupon.getBiz();
            String bizName = bizMap.get(biz);
            if (StringUtils.isNotBlank(bizName)) {
                String number = availableCoupon.getCouponValue().getNumber();
                String text = String.format(discountReplace, bizName, number);
                fieldResultMap.put(FieldConstant.COPY_WRITING, text);
                QMonitor.recordOne("default_coupon_replace_strategy_replace_discount_success");
                return fieldResultMap;
            }
        }
        QMonitor.recordOne("default_coupon_replace_strategy_replace_fail");
        return fieldResultMap;
    }

    public List<AvailableCoupon> getAmountCoupons(List<AvailableCoupon> coupons) {
        return coupons.stream()
                .filter(coupon -> coupon.getCouponValue() != null
                        && bizMap.containsKey(coupon.getBiz())
                        && coupon.getCouponValue().getType() == AmountTypeEnum.AMOUNT.getCode()
                        && isNumberInRange(coupon.getCouponValue().getNumber(), minAmount, maxAmount))
                .sorted((c1, c2) -> Double.compare(Double.parseDouble(c2.getCouponValue().getNumber()), Double.parseDouble(c1.getCouponValue().getNumber())))
                .collect(Collectors.toList());
    }

    private boolean isNumberInRange(String numberStr, double min, double max) {
        try {
            double number = Double.parseDouble(numberStr);
            return number >= min && number <= max;
        } catch (NumberFormatException e) {
            QMonitor.recordOne("DefaultCouponSubTitleReplacer_numberFormat_error");
            log.error("DefaultCouponSubTitleReplacer_numberFormat_error", e);
            return false;
        }
    }

    public List<AvailableCoupon> getDiscountCoupons(List<AvailableCoupon> coupons) {
        return coupons.stream()
                .filter(coupon -> coupon.getCouponValue() != null
                        && bizMap.containsKey(coupon.getBiz())
                        && coupon.getCouponValue().getType() == AmountTypeEnum.DISCOUNT.getCode()
                        && NumberUtils.isNumber(coupon.getCouponValue().getNumber()))
                .sorted(Comparator.comparingDouble(c -> Double.parseDouble(c.getCouponValue().getNumber())))
                .collect(Collectors.toList());
    }

}
