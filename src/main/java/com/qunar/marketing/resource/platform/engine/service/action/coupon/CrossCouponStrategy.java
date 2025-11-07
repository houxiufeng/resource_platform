package com.qunar.marketing.resource.platform.engine.service.action.coupon;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CrossPopDqInvoker;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency.CrossCouponService;
import com.qunar.marketing.resource.platform.position.model.vo.OneImageOneTextVo;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Service;
import qunar.api.pojo.Limit;
import qunar.tc.ordercenter.api.common.ConditionKeys;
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
 * @Author zichengc.li
 * @Date 2024/12/20 20:27
 * @Description 交叉-券策略
 */
@Slf4j
@Service("crossCouponStrategy")
public class CrossCouponStrategy implements CouponHandleStrategy {

    @DubboReference(version = "1.0.0", registry = "order", id = "orderQueryService", check = false, timeout = 500, cluster = "failfast")
    private OrderQueryService orderQueryService;

    @QMapConfig(value = "resource.properties", key = "jiaochaquanReplaceJumpUrl", defaultValue = "/pages/ticket/index/index?ticketListCity=北京")
    private static String jiaochaquanReplaceJumpUrl;

    @Resource
    private CrossPopDqInvoker crossPopDqInvoker;

    @Resource
    private ResourcePositionService resourcePositionService;


    @Override
    public ActionResult handleCoupon(ActionContext actionContext) {
        long start = System.currentTimeMillis();
        try {
            String userId = actionContext.getReqContext().getUserId();
            String userName = actionContext.getReqContext().getUserName();
            if (StringUtils.isBlank(userId) || StringUtils.isBlank(userName)) {
                return ActionResult.fail(FailReasonEnum.PARAM_ILLEGAL);
            }

            if (!resourcePositionService.filterActivityId(actionContext.getReqContext().getActivityId())) {
                return ActionResult.fail(FailReasonEnum.ACTIVITY_FILTER);
            }

            CrossCouponService.ShowData showData = crossPopDqInvoker.getCrossPop(userName, userId, "mini_program_order_ticket");
            Boolean showBanner = Optional.ofNullable(showData).map(item -> item.isDisplayHotelFlowOrderBanner()).orElse(Boolean.FALSE);
            if (!showBanner) {
                return ActionResult.fail(FailReasonEnum.RESULT_FAIL);
            }

            OrderQuery orderQuery = new OrderQuery();
            Date now = new Date();
            orderQuery.addCondition(ConditionKeys.beginTime, JodaTimeUtils.addDay(now, -15));
            orderQuery.addSort(OrderQuery.SortKeys.orderTime);
            orderQuery.setLimit(new Limit(100));
            orderQuery.addCondition(ConditionKeys.endTime, now);
            orderQuery.addCondition(ConditionKeys.userName, actionContext.getReqContext().getUserName());
            orderQuery.addCondition(ConditionKeys.businessType, BusinessType.hotel);

            ResultList<Order> query = orderQueryService.query(orderQuery);
            if (query == null || CollectionUtils.isEmpty(query.getItems())) {
                log.info("用户：{}没有酒店订单", actionContext.getReqContext().getUserName());
                return ActionResult.fail(FailReasonEnum.RESULT_EMPTY);
            }

            List<Order> items = query.getItems();
            List<Order> collect = items.stream().filter(s -> s.getSysCode() == 1005).collect(Collectors.toList());
            if (CollectionUtils.isEmpty(collect)) {
                log.info("用户：{}没有国内酒店订单", actionContext.getReqContext().getUserName());
                return ActionResult.fail(FailReasonEnum.RESULT_EMPTY);
            }
            log.info("用户：{}过滤国内酒店订单结果：{}", actionContext.getReqContext().getUserName(), collect.get(0).getOrderNo());

            ValueNode node = collect.get(0).getNode();
            String city = node.firstChild("product.common.city").getType() == ValueNode.Type.NULL ? null : node.firstChild("product.common.city").toString();
            if (StringUtils.isBlank(city)) {
                return ActionResult.fail(FailReasonEnum.PARAM_ILLEGAL);
            }

            // 获取上下文信息
            PromoteActivityStrategyHistoryDomain activityStrategy = actionContext.getStrategyConfig();
            // 替换跳转链接
            List<OneImageOneTextVo> oneImageOneTextVos = JsonUtils.fromJson(activityStrategy.getContentConfig(), JsonUtils.buildCollectionType(List.class, OneImageOneTextVo.class));
            oneImageOneTextVos.forEach(oneImageOneTextVo -> {
                if (oneImageOneTextVo.getJumpUrl().contains(jiaochaquanReplaceJumpUrl)) {
                    String replace = oneImageOneTextVo.getJumpUrl().replace("ticketListCity=北京", "ticketListCity=" + city);
                    QMonitor.recordOne("cross_coupon_service_replace_jump_url");
                    log.info("用户：{}，替换跳转链接：{}，替换后：{}", actionContext.getReqContext().getUserName(), oneImageOneTextVo.getJumpUrl(), replace);
                    oneImageOneTextVo.setJumpUrl(replace);
                }
            });
            activityStrategy.setContentConfig(JsonUtils.toJson(oneImageOneTextVos));
            return ActionResult.success();
        } catch (Exception e) {
            log.error("OrderQueryService_query_exception, strategyId:{}, reqContext:{}", actionContext.getStrategyConfig().getId(), JsonUtils.toJson(actionContext.getReqContext()), e);
            QMonitor.recordOne("OrderQueryService_query_exception");
            return ActionResult.fail(FailReasonEnum.EXECUTE_ERROR);
        } finally {
            QMonitor.recordQuantile("OrderQueryService_query_latency", System.currentTimeMillis() - start);
        }
    }


}
