package com.qunar.marketing.resource.platform.manager.service;

import com.google.common.collect.Sets;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Set;

/**
 * @Author huihui.yan
 * @Date 2025/1/8
 * @Description
 */
@Service
public class ResourceManagerCommonService {

    @QMapConfig(value = "resource.properties", key = "default_responsible", defaultValue = "xiufeng.hou,xiaokai.lin,lifei.guo,zichengc.li,yunhe.wei,shanshan.zhan,leileil.zhang,zhongzheng.wang")
    private Set<String> defaultResponsible;


    /**
     * 获取兜底管理员身份
     * @return
     */
    public Set<String> defaultResponsible() {
        return Sets.newHashSet(defaultResponsible);
    }

}
