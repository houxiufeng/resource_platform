package com.qunar.marketing.resource.platform.common.invoker;

import com.qunar.flight.qmonitor.QMonitor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Service;
import qunar.api.pojo.Limit;
import qunar.tc.ordercenter.api.common.ConditionKeys;
import qunar.tc.ordercenter.api.face.OrderQuery;
import qunar.tc.ordercenter.api.face.ResultList;
import qunar.tc.ordercenter.consumer.api.OrderQueryService;
import qunar.tc.ordercenter.consumer.pojo.BusinessType;
import qunar.tc.ordercenter.consumer.pojo.Order;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Date;
import java.util.List;

/**
 * @Author huihui.yan
 * @Date 2024/3/16
 * @Description
 */
@Slf4j
@Service
public class OrderQueryInvoker {

    @DubboReference(version = "1.0.0", registry = "order", id = "orderQueryService", check = false, timeout = 500, cluster = "failfast")
    private OrderQueryService orderQueryService;

    @QMapConfig(value = "invoker.properties", key = "order_query_limit", defaultValue = "100")
    private volatile int orderQueryLimit;

    /**
     * 根据用户名，查询一段时间内的订单
     *
     * @param userName         用户名
     * @param businessTypeList 业务线
     * @param begin            开始时间
     * @param end              结束时间
     * @return 结束
     */
    public List<Order> queryOrders(String userName, List<BusinessType> businessTypeList, Date begin, Date end) {
        long startTime = System.currentTimeMillis();
        try {
            OrderQuery orderQuery = new OrderQuery();
            orderQuery.addCondition(ConditionKeys.businessType, businessTypeList);
            orderQuery.addCondition(ConditionKeys.beginTime, begin);
            orderQuery.addCondition(ConditionKeys.endTime, end);
            orderQuery.addCondition(ConditionKeys.userName, userName);
            orderQuery.addSort(OrderQuery.SortKeys.orderTime, false);
            orderQuery.setLimit(new Limit(0, orderQueryLimit));
            ResultList<Order> resultList = orderQueryService.query(orderQuery);
            return resultList.getItems();
        } catch (Exception e) {
            log.error("查询订单发生错误, userName:{}, businessTypeList:{}, begin:{}, end:{}", userName, businessTypeList, begin, end, e);
            QMonitor.recordOne("query_order_error");
            return null;
        } finally {
            QMonitor.recordQuantile("query_order", System.currentTimeMillis() - startTime);
        }
    }


}
