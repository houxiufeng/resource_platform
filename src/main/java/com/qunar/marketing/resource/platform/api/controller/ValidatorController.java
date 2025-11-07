package com.qunar.marketing.resource.platform.api.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import qunar.tc.qconfig.client.validate.AbstractQTableValidator;
import qunar.tc.qconfig.client.validate.ValidatorUtil;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Map;


/**
 * 配置文件校验controller
 *
 * @author huihui.yan
 * @Date 2024年9月29日11:37:55
 */
@RestController
@RequestMapping("inner")
@Slf4j
public class ValidatorController {

    public Map<String, AbstractQTableValidator> validatorMap;

    @Autowired
    public ValidatorController(Map<String, AbstractQTableValidator> validatorMap) {
        this.validatorMap = validatorMap;
    }

    @RequestMapping("/config/validate/{validateServiceName}")
    public void validate(HttpServletRequest req, HttpServletResponse resp, @PathVariable String validateServiceName) {
        ValidatorUtil.validate(req, resp, validatorMap.get(validateServiceName));
    }
}
