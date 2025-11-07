package com.qunar.marketing.resource.platform.position.controller;

import com.gobrs.async.core.config.ConfigFactory;
import com.gobrs.async.core.config.GobrsAsyncRule;
import com.gobrs.async.core.holder.BeanHolder;
import com.google.common.collect.Lists;
import com.qunar.market.util.FeiShuUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.CreditGrantDqInvoker;
import com.qunar.marketing.resource.platform.api.invoker.ThorCouponGrantDqInvoker;
import com.qunar.marketing.resource.platform.common.invoker.FeiShuInvoker;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.engine.StrategyContainer;
import com.qunar.redis.storage.Sedis3;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/position")
@Slf4j
public class IndexController {

    @Autowired
    private GobrsFacade gobrsFacade;

    @Resource
    private ThorCouponGrantDqInvoker thorCouponGrantDqInvoker;

    @Resource
    private CreditGrantDqInvoker creditGrantDqInvoker;

    @Resource(name = "resourcePlatformRedis")
    private Sedis3 resourcePlatformRedis;

    @Resource
    private MybatisManager mybatisManager;

    @Resource
    private FeiShuInvoker feiShuInvoker;

    @GetMapping("/index")
    @ResponseBody
    public String index() {
        return "success";
    }

    @GetMapping("/fs")
    @ResponseBody
    public String fs(Integer type, String ids, String msg) {
        Set<String> collect = Arrays.stream(ids.split(",")).collect(Collectors.toSet());
        String s  = "";
        if (type == 0) {
            s = s + FeiShuUtil.sendGroupMessage(collect, "mkt_resource_platform_robot", msg, "mkt_resource_platform:77df79897110951a754dd39de25a4b79");
        } else {
            s = s + FeiShuUtil.sendSingleMessage(collect, "mkt_resource_platform_robot", msg, "mkt_resource_platform:77df79897110951a754dd39de25a4b79");
        }
        return s;
    }

    @GetMapping("/gift")
    @ResponseBody
    public List<AvailableCoupon> gift(String userName, String giftId) {
        return thorCouponGrantDqInvoker.couponAcquire(userName, giftId);
    }

    @GetMapping("/creditGrant")
    @ResponseBody
    public CreditGrantDqInvoker.QueryCreditNoteResponse creditGrant(String userName, String fromPage, String biz) {
        CreditGrantDqInvoker.QueryCreditNoteResponse creditNoteResponse = creditGrantDqInvoker.queryUserLastWaitCompleteCreditNote(userName, Lists.newArrayList(biz.split(",")), fromPage);
        return creditNoteResponse;
    }

    /**
     * 验证redis的值是否正确
     * @param key
     * @return
     */
    @GetMapping("/redis")
    @ResponseBody
    public Map<String, String> redis(String key) {
        Map<String, String> map = new HashMap<>();
        map.put("resourcePlatformRedis", resourcePlatformRedis.get(key));
        return map;
    }

    /**
     * 验证mysql的值是否正确
     * @param id
     * @return
     */
    @GetMapping("/mysql")
    @ResponseBody
    public ResourcePositionDomain mysql(Long id) {
        return mybatisManager.getResourcePositionMapper().selectByPrimaryKey(id);
    }


    @GetMapping("/rules/{ruleName}")
    @ResponseBody
    public String getRule(@PathVariable String ruleName) {
        ConfigFactory configFactory = BeanHolder.getBean(ConfigFactory.class);
        GobrsAsyncRule gobrsAsyncRule = configFactory.getProcessRules().get(ruleName);
        return JsonUtils.toJson(gobrsAsyncRule);
    }

    @GetMapping("/ruleExist/{ruleName}")
    @ResponseBody
    public Boolean ruleExist(@PathVariable String ruleName) {
        return gobrsFacade.ruleExist(ruleName);
    }

    @GetMapping("/rules")
    @ResponseBody
    public String getRules() {
        ConfigFactory configFactory = BeanHolder.getBean(ConfigFactory.class);
        Map<String, GobrsAsyncRule> processRules = configFactory.getProcessRules();
        String json = JsonUtils.toJson(processRules);
        System.out.println(json);
        return json;
    }


    @GetMapping("/allCrowdStrategies")
    @ResponseBody
    public String lists() {
        return JsonUtils.toJson(StrategyContainer.getAllCrowdStrategies());
    }


}
