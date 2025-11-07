package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.fasterxml.jackson.databind.JavaType;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CouponCenterDqInvoker;
import com.qunar.marketing.resource.platform.common.model.AppletBizCouponInfo;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.OneImageOneTextVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.ordercenter.api.exception.ServiceException;

import javax.annotation.Resource;
import java.util.List;

/**
 * 业务线优惠券最大金额
 * （小程序代金券中心）
 * @author xiaokai.lin
 * @date 2024/4/1 17:51
 */
@Slf4j
@Service
public class BizMaxValueServiceImpl implements ExternalDependencyService {

    private final static String COPY_WRITING = "您有%s张代金券，今日下单最高省%s元";
    @Resource
    private CouponCenterDqInvoker couponCenterDqInvoker;

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        // 校验用户名
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        String userId = userRequestContext.getUserId();
        String biz = userRequestContext.getBiz();
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(biz)) {
            return false;
        }
        // 请求代金券中心
        AppletBizCouponInfo couponInfo = couponCenterDqInvoker.getAppletCouponByBiz(biz, userId);
        if (couponInfo == null) {
            log.info("get_applet_coupon_info_is_null, userId:{}", userId);
            QMonitor.recordOne("get_applet_coupon_info_is_null");
            return false;
        }
        // 取券数量和金额
        List<AppletBizCouponInfo.Tab> tabList = couponInfo.getTab();
        AppletBizCouponInfo.Tab tab = tabList.get(0);
        double amount = tab.getMaxDiscountAmount();
        int count = tab.getCount();
        // 设置上线文信息
        PositionStrategyContext.ResultInfo resultInfo = strategyContext.getResultInfo();
        PositionStrategyContext.CouponCenterInfo couponCenterInfo = PositionStrategyContext
                .CouponCenterInfo.builder().couponTotal(count).maxValue(amount).build();
        resultInfo.setCouponCenterInfo(couponCenterInfo);
        return true;
    }

    @Override
    public void process(PositionStrategyContext strategyContext) throws ServiceException {
        // 获取上下文信息
        PositionStrategyContext.ResultInfo resultInfo = strategyContext.getResultInfo();
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        PositionStrategyContext.CouponCenterInfo couponCenterInfo = resultInfo.getCouponCenterInfo();
        PromoteActivityStrategyHistoryDomain activityStrategy = configInfo.getPromoteActivityStrategyHistoryDomain();
        // 取券数量和金额
        Double maxValue = couponCenterInfo.getMaxValue();
        Integer couponTotal = couponCenterInfo.getCouponTotal();
        String copyWriting = String.format(COPY_WRITING, couponTotal, maxValue);
        // 解析配置的素材
        String contentConfig = activityStrategy.getContentConfig();
        JavaType javaType = JsonUtils.buildCollectionType(List.class, OneImageOneTextVo.class);
        List<OneImageOneTextVo> oneImageOneTextVoList = JsonUtils.fromJson(contentConfig, javaType);
        // 设置素材的文案
        if (CollectionUtils.isNotEmpty(oneImageOneTextVoList)) {
            OneImageOneTextVo oneImageOneTextVo = oneImageOneTextVoList.get(0);
            oneImageOneTextVo.setCopyWriting(copyWriting);
            activityStrategy.setContentConfig(JsonUtils.toJson(oneImageOneTextVoList));
        }
    }
}
