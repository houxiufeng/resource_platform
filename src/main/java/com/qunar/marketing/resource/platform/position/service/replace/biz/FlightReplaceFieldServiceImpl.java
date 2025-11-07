package com.qunar.marketing.resource.platform.position.service.replace.biz;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.enums.SysCodeEnum;
import com.qunar.marketing.resource.platform.common.invoker.AigcInvoker;
import com.qunar.marketing.resource.platform.common.invoker.FlightLowPriceQueryInvoker;
import com.qunar.marketing.resource.platform.common.invoker.OrderQueryInvoker;
import com.qunar.marketing.resource.platform.position.config.ResourceReplaceContentConfig;
import com.qunar.marketing.resource.platform.position.enums.BusinessTypeEnum;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceFiledDto;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.common.URL;
import org.springframework.stereotype.Service;
import qunar.tc.ordercenter.api.node.ValueNode;
import qunar.tc.ordercenter.consumer.pojo.BusinessType;
import qunar.tc.ordercenter.consumer.pojo.Order;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.URL_HY;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.URL_SUFFIX;

/**
 * @author yunhe.wei
 */
@Service
@Slf4j
public class FlightReplaceFieldServiceImpl implements ReplaceFieldService {

    @Resource
    private AigcInvoker aigcInvoker;

    @Resource
    private OrderQueryInvoker orderQueryInvoker;

    @QMapConfig(value = "resource_replace_content.properties", key = "FLIGHT_JUMP_URL", defaultValue = "https://touch.qunar.com/lowFlight/index?cat=touchjpgg&from=touchjpgg&depCity=%s&arrCity=%s")
    private static String FLIGHT_JUMP_URL;

    @QMapConfig(value = "resource_replace_content.properties", key = "FLIGHT_ORDER_LIMIT_MONEY", defaultValue = "500")
    private static int FLIGHT_ORDER_LIMIT_MONEY;


    @QMapConfig(value = "resource_replace_content.properties", key = "FLIGHT_AIGC_TOP_TITLE_URL_TIME", defaultValue = "2024-04-11")
    private static String FLIGHT_AIGC_TOP_TITLE_URL_TIME;

    @QMapConfig(value = "resource_replace_content.properties", key = "FLIGHT_AIGC_TOP_TITLE_URL_NICK_NAME", defaultValue = "魏云鹤")
    private static String FLIGHT_AIGC_TOP_TITLE_URL_NICK_NAME;

    @QMapConfig(value = "resource_replace_content.properties", key = "FLIGHT_AIGC_TOP_TITLE_URL_TEMPLATE_ID", defaultValue = "1")
    private static String FLIGHT_AIGC_TOP_TITLE_URL_TEMPLATE_ID;

    @QMapConfig(value = "resource_replace_content.properties", key = "FLIGHT_ORDER_LIMIT_DAY", defaultValue = "7")
    private static int FLIGHT_ORDER_LIMIT_DAY;

    @QMapConfig(value = "resource_replace_content.properties", key = "FLIGHT_INNER_ORDER_SUCCESS_STATUS", defaultValue = "2,93,5,40")
    private static List<String> FLIGHT_INNER_ORDER_SUCCESS_STATUS;

    @QMapConfig(value = "resource_replace_content.properties", key = "FLIGHT_INT_ORDER_SUCCESS_STATUS", defaultValue = "5")
    private static List<String> FLIGHT_INT_ORDER_SUCCESS_STATUS;

    public static final String URL_SUFFIX = "&bd_source=appyaoka1&type=navibar-none";

    @Resource
    private FlightLowPriceQueryInvoker flightLowPriceQueryInvoker;

    @Override
    public boolean support(String biz) {
        return BusinessTypeEnum.FLIGHT.name().equals(biz);
    }

    @Override
    public String replaceJumpUrl(ReplaceFiledDto replaceFiledDto) {
        log.info("Flight replaceJumpUrl replaceFiledDto:{}", JsonUtils.toJson(replaceFiledDto));
        String fromCity = replaceFiledDto.getUserIntention().getFromCity();
        String intentionCity = replaceFiledDto.getUserIntention().getIntentionCity();
        String url = String.format(FLIGHT_JUMP_URL, fromCity, intentionCity);
        return URL_HY + URL.encode(url) + URL_SUFFIX;
    }

    @Override
    public String replaceTopTitleUrlUrl(ReplaceFiledDto replaceFiledDto) {
        log.info("Flight replaceTopTitleUrlUrl replaceFiledDto:{}", JsonUtils.toJson(replaceFiledDto));
        if (StringUtils.isBlank(replaceFiledDto.getUserIntention().getFromCity())) {
            return null;
        }
        // 校验7天内是否下过本航线的机票订单
        Date now = new Date();
        List<Order> orders = orderQueryInvoker.queryOrders(replaceFiledDto.getUserName(), Lists.newArrayList(BusinessType.flight), JodaTimeUtils.addDay(now, -FLIGHT_ORDER_LIMIT_DAY), now);
        if (CollectionUtils.isNotEmpty(orders)) {
            List<Order> collect = orders.stream()
                    // 过滤订单状态
                    .filter(s -> {
                        if (s.getSysCode() == SysCodeEnum.FLIGHT_INNER.getCode()) {
                            return FLIGHT_INNER_ORDER_SUCCESS_STATUS.contains(String.valueOf(s.getStatus()));
                        }
                        if (s.getSysCode() == SysCodeEnum.FLIGHT_INT.getCode()) {
                            return FLIGHT_INT_ORDER_SUCCESS_STATUS.contains(String.valueOf(s.getStatus()));
                        }
                        return false;
                    })
                    // 过滤订单中是否有本航线的机票
                    .filter(order -> {
                        ValueNode node = order.getNode();
                        String s = node.firstChild("product.segments").getType() == ValueNode.Type.NULL ? null : node.firstChild("product.segments").toJson();
                        if (StringUtils.isBlank(s)) {
                            return false;
                        }
                        List<FlightProductSegment> flightProductSegmentList = JsonUtils.fromJson(s, JsonUtils.buildCollectionType(List.class, FlightProductSegment.class));
                        if (CollectionUtils.isEmpty(flightProductSegmentList)) {
                            return false;
                        }
                        return flightProductSegmentList.stream().anyMatch(f -> f.getDeparture().getCity().equals(replaceFiledDto.getUserIntention().getFromCity()) && f.getArrival().getCity().equals(replaceFiledDto.getUserIntention().getIntentionCity()));
                    }).collect(Collectors.toList());

            if (CollectionUtils.isNotEmpty(collect)) {
                QMonitor.recordOne("user_already_order_flight");
                log.info("用户{}在{}天内下过{}到{}的机票订单orderNo:{},orderStatus:{}", replaceFiledDto.getUserName(), FLIGHT_ORDER_LIMIT_DAY, replaceFiledDto.getUserIntention().getFromCity(), replaceFiledDto.getUserIntention().getIntentionCity(), collect.get(0).getOrderNo(), collect.get(0).getStatus());
                return null;
            }
        }
        ResourceReplaceContentConfig.ResourceReplace resourceReplace = ResourceReplaceContentConfig.getResourceReplace(replaceFiledDto.getResourceCode(), replaceFiledDto.getUserIntention().getIntentionBiz());
        if (resourceReplace == null) {
            return null;
        }
        String mainTitle = resourceReplace.getMainTitlePrefix() + replaceFiledDto.getUserIntention().getIntentionCity() + resourceReplace.getMainTitleSuffix();
        String flightMoney = getFlightMoney(replaceFiledDto);
        if (StringUtils.isBlank(flightMoney)) {
            return null;
        }
        String subTitle = resourceReplace.getSubTitlePrefix() + flightMoney + resourceReplace.getSubTitleSuffix();

        AigcInvoker.AigcParam build = AigcInvoker.AigcParam.builder()
                .mainTitle(mainTitle)
                .subtitle(subTitle)
                .time(FLIGHT_AIGC_TOP_TITLE_URL_TIME)
                .nickname(FLIGHT_AIGC_TOP_TITLE_URL_NICK_NAME)
                .templateId(FLIGHT_AIGC_TOP_TITLE_URL_TEMPLATE_ID)
                .build();
        return aigcInvoker.getImage(build);
    }

    private String getFlightMoney(ReplaceFiledDto replaceFiledDto) {
        FlightLowPriceQueryInvoker.FlightLowPrice flightMoney = flightLowPriceQueryInvoker.getFlightMoney(replaceFiledDto.getUserName(), replaceFiledDto.getCparam(), replaceFiledDto.getUserIntention().getIntentionCity(), replaceFiledDto.getUserIntention().getFromCity());
        log.info("用戶{},查询机票价格结果:{}", replaceFiledDto.getUserName(), JsonUtils.toJson(replaceFiledDto));
        if (flightMoney == null) {
            return null;
        }
        int money = flightMoney.getMoney();
        // 500元以上打折
        if (money <= FLIGHT_ORDER_LIMIT_MONEY) {
            // 500元以以下 机票价格向上取整，后两位数字小于等于50且大于0的，按50取值（如320则取值到350）；后两位数字大于50的向上取值精确到百位（如360则取值到400）；后两位都为0则不变
            int res = this.roundUpTicketPrice(money);
            return String.valueOf(res);
        }
        if (StringUtils.isBlank(flightMoney.getDiscount())) {
            return null;
        }
        return flightMoney.getDiscount() + CommonConstant.ZHE;
    }

    private int roundUpTicketPrice(int price) {
        int lastTwoDigits = price % 100;
        if (lastTwoDigits > 0 && lastTwoDigits <= 50) {
            return price - lastTwoDigits + 50;
        } else if (lastTwoDigits > 50) {
            return price - lastTwoDigits + 100;
        } else {
            return price;
        }
    }


    @Data
    private static class FlightProductSegment {
        FlightDeparture departure;
        FlightArrival arrival;
    }

    @Data
    private static class FlightDeparture {
        String city;
    }

    @Data
    private static class FlightArrival {
        String city;
    }
}
