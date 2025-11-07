package com.qunar.marketing.resource.platform.engine.service.action.coupon;

import com.google.common.collect.Lists;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.TrainNewUserWelfareDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.IdentityEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.dto.TrainNewUserWelfareDto;
import com.qunar.marketing.resource.platform.position.model.vo.TrainNewUserWelfareCouponVo;

import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

/**
 * 火车票新客权益券策略
 * 参见：<a href="https://hf7l9aiqzx.feishu.cn/wiki/A5W4whcF2iir63kaU3bcs6kOn6g">
 * @author leileil.zhang
 */
@Slf4j
@Service("trainNewUserWelfareStrategy")
public class TrainNewUserWelfareStrategy implements CouponHandleStrategy {

    @Resource
    private TrainNewUserWelfareDqInvoker trainNewUserWelfareDqInvoker;

    @Override
    public ActionResult handleCoupon(ActionContext actionContext) {
        List<TrainNewUserWelfareCouponVo> couponVos = Lists.newArrayList();

        UserRequestContext reqContext = actionContext.getReqContext();
        TrainNewUserWelfareDto trainNewUserWelfareDto = trainNewUserWelfareDqInvoker.queryWelfare(reqContext.getUserName(), reqContext.getUserId());
        //返回结果为空前端会兜底,也算替换成功了
        if (Objects.isNull(trainNewUserWelfareDto) || CollectionUtils.isEmpty(trainNewUserWelfareDto.getActivityPrivilegeList())) {
            QMonitor.recordOne("get_perception_available_coupon_is_null");
        } else {
            couponVos = trainNewUserWelfareDto.getActivityPrivilegeList().stream().map(this::transformData).collect(Collectors.toList());
        }
        // 结果封装
        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(couponVos));
        IdentityEnum identityEnum = Optional.ofNullable(actionContext.getResourceContext().getIdentityEnumList()).map(x -> x.get(0)).map(IdentityEnum::valueOf).orElse(null);
        actionContext.getResourceContext().setCouponType(Optional.ofNullable(identityEnum).map(IdentityEnum::getCode).orElse(null));
        return ActionResult.success();
    }

    private TrainNewUserWelfareCouponVo transformData(TrainNewUserWelfareDto.ActivityPrivilegeDTO privilegeDTO) {
        TrainNewUserWelfareCouponVo welfareCouponVo = new TrainNewUserWelfareCouponVo();
        welfareCouponVo.setPrivilegeType(privilegeDTO.getPrivilegeType());
        welfareCouponVo.setName(privilegeDTO.getPrivilegeName());
        welfareCouponVo.setAmount(privilegeDTO.getAmount());
        welfareCouponVo.setDesc(privilegeDTO.getPrivilegeDesc());
        welfareCouponVo.setSimpleDesc(privilegeDTO.getPrivilegeSimpleDesc());
        return welfareCouponVo;
    }
}
