package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CrossPopDqInvoker;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.OneImageOneTextVo;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import com.qunar.marketing.ucenter.big.cross.api.api.CrossPopService;
import com.qunar.marketing.ucenter.big.cross.api.model.PopResultVo;
import com.qunar.marketing.ucenter.big.cross.api.model.cross.BaseCrossPopVo;
import com.qunar.marketing.ucenter.big.cross.api.model.cross.CrossCommonParam;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Service;
import qunar.api.pojo.Limit;
import qunar.tc.ordercenter.api.common.ConditionKeys;
import qunar.tc.ordercenter.api.exception.ServiceException;
import qunar.tc.ordercenter.api.face.OrderQuery;
import qunar.tc.ordercenter.api.face.ResultList;
import qunar.tc.ordercenter.api.node.ValueNode;
import qunar.tc.ordercenter.consumer.api.OrderQueryService;
import qunar.tc.ordercenter.consumer.pojo.BusinessType;
import qunar.tc.ordercenter.consumer.pojo.Order;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * @author yunhe.wei
 */
@Service
@Slf4j
public class CrossCouponService implements ExternalDependencyService {
    @DubboReference(version = "1.0.0", registry = "jiaochaquan", id = "crossPopService", check = false, timeout = 500, cluster = "failfast")
    private CrossPopService crossPopService;

    @DubboReference(version = "1.0.0", registry = "order", id = "orderQueryService", check = false, timeout = 500, cluster = "failfast")
    private OrderQueryService orderQueryService;

    @QMapConfig(value = "resource.properties", key = "jiaochaquanReplaceJumpUrl", defaultValue = "/pages/ticket/index/index?ticketListCity=北京")
    private static String jiaochaquanReplaceJumpUrl;

    @QMapConfig(value = "resource.properties", key = "crossPopDqSwitch", defaultValue = "false")
    private static boolean crossPopDqSwitch;

    @Resource
    private CrossPopDqInvoker crossPopDqInvoker;

    @Resource
    private ResourcePositionService resourcePositionService;

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        String userName = userRequestContext.getUserName();
        String userId = userRequestContext.getUserId();
        if (StringUtils.isBlank(userName) || StringUtils.isBlank(userId)) {
            return false;
        }

        if (!resourcePositionService.filterActivityId(userRequestContext.getActivityId())) {
            return false;
        }

        if (!crossPopDqSwitch) {
            return getCrossPopDubbo(strategyContext);
        }

        ShowData showData = crossPopDqInvoker.getCrossPop(userName, userId, "mini_program_order_ticket");
        return Optional.ofNullable(showData).map(item -> item.displayHotelFlowOrderBanner).orElse(Boolean.FALSE);
    }

    private Boolean getCrossPopDubbo(PositionStrategyContext strategyContext) {
        CrossCommonParam crossCommonParam = new CrossCommonParam();
        crossCommonParam.setUserId(strategyContext.getUserRequestContext().getUserId());
        crossCommonParam.setUserName(strategyContext.getUserRequestContext().getUserName());
        crossCommonParam.setScene("mini_program_order_ticket");
        long start = System.currentTimeMillis();
        try {
            PopResultVo<BaseCrossPopVo> pop = crossPopService.pop(crossCommonParam);
            log.info("用户：{}查询交叉券入参：{}，出参：{}", strategyContext.getUserRequestContext().getUserName(), JsonUtils.toJson(crossCommonParam), JsonUtils.toJson(pop));
            if (pop == null || pop.getData() == null || pop.getData().getShowData() == null) {
                QMonitor.recordOne("cross_coupon_service_pop_null");
                return false;
            }
            // 转换格式
            ShowData showData = JsonUtils.fromJson(JsonUtils.toJson(pop.getData().getShowData()), ShowData.class);
            if (showData == null) {
                QMonitor.recordOne("cross_coupon_service_show_data_null");
                return false;
            }
            return showData.isDisplayHotelFlowOrderBanner();
        } catch (Exception e) {
            log.error("用户：{}查询交叉券异常：{}", strategyContext.getUserRequestContext().getUserName(), e.getMessage(), e);
            QMonitor.recordOne("cross_coupon_service_pop_exception");
            return false;
        } finally {
            QMonitor.recordQuantile("cross_coupon_service_pop_latency", System.currentTimeMillis() - start);
        }
    }

    @Override
    public void process(PositionStrategyContext strategyContext) throws ServiceException {
        OrderQuery orderQuery = new OrderQuery();
        Date now = new Date();
        orderQuery.addCondition(ConditionKeys.beginTime, JodaTimeUtils.addDay(now, -15));
        orderQuery.addSort(OrderQuery.SortKeys.orderTime);
        orderQuery.setLimit(new Limit(100));
        orderQuery.addCondition(ConditionKeys.endTime, now);
        orderQuery.addCondition(ConditionKeys.userName, strategyContext.getUserRequestContext().getUserName());
        orderQuery.addCondition(ConditionKeys.businessType, BusinessType.hotel);
        long start = System.currentTimeMillis();
        try {
            ResultList<Order> query = orderQueryService.query(orderQuery);
            if (query == null || CollectionUtils.isEmpty(query.getItems())) {
                log.info("用户：{}没有酒店订单", strategyContext.getUserRequestContext().getUserName());
                return;
            }
            List<Order> items = query.getItems();
            List<Order> collect = items.stream().filter(s -> s.getSysCode() == 1005).collect(Collectors.toList());
            if (CollectionUtils.isEmpty(collect)) {
                log.info("用户：{}没有国内酒店订单", strategyContext.getUserRequestContext().getUserName());
                return;
            }
            log.info("用户：{}过滤国内酒店订单结果：{}", strategyContext.getUserRequestContext().getUserName(), collect.get(0).getOrderNo());

            ValueNode node = collect.get(0).getNode();
            String city = node.firstChild("product.common.city").getType() == ValueNode.Type.NULL ? null : node.firstChild("product.common.city").toString();
            if (StringUtils.isBlank(city)) {
                return;
            }
            // 获取上下文信息
            PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
            PromoteActivityStrategyHistoryDomain activityStrategy = configInfo.getPromoteActivityStrategyHistoryDomain();
            // 替换跳转链接
            List<OneImageOneTextVo> oneImageOneTextVos = JsonUtils.fromJson(activityStrategy.getContentConfig(), JsonUtils.buildCollectionType(List.class, OneImageOneTextVo.class));
            oneImageOneTextVos.forEach(oneImageOneTextVo -> {
                if (oneImageOneTextVo.getJumpUrl().contains(jiaochaquanReplaceJumpUrl)) {
                    String replace = oneImageOneTextVo.getJumpUrl().replace("ticketListCity=北京", "ticketListCity=" + city);
                    QMonitor.recordOne("cross_coupon_service_replace_jump_url");
                    log.info("用户：{}，替换跳转链接：{}，替换后：{}", strategyContext.getUserRequestContext().getUserName(), oneImageOneTextVo.getJumpUrl(), replace);
                    oneImageOneTextVo.setJumpUrl(replace);
                }
            });
            activityStrategy.setContentConfig(JsonUtils.toJson(oneImageOneTextVos));
        } catch (Exception e) {
            log.error("OrderQueryService_query_exception, orderQuery:{}", JsonUtils.toJson(orderQuery), e);
            QMonitor.recordOne("OrderQueryService_query_exception");
        } finally {
            QMonitor.recordQuantile("OrderQueryService_query_latency", System.currentTimeMillis() - start);
        }

    }


    @Data
    public static class ShowData {
        private boolean displayHotelFlowOrderBanner;
    }
}
