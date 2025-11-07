package com.qunar.marketing.resource.platform.position.render;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.market.util.MD5Utils;
import com.qunar.marketing.resource.platform.common.invoker.EmailInvoker;
import com.qunar.marketing.resource.platform.common.invoker.TagInvoker;
import com.qunar.marketing.resource.platform.common.model.EmailParam;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.PutInEnum;
import com.qunar.marketing.resource.platform.position.enums.ResourceTypeEnum;
import com.qunar.marketing.resource.platform.position.model.CtrCvrData;
import com.qunar.marketing.resource.platform.position.model.vo.FourGraphOneTextVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @author xiaokai.lin
 * @date 2023/11/27 17:18
 */
@Slf4j
@Component
public class FourImageOneTitleRender extends AbstractStaticContentRender<FourGraphOneTextVo> {

    @Resource
    private TagInvoker tagInvoker;

    @Resource
    private RedisManager redisManager;

    @Resource
    private EmailInvoker emailInvoker;

    @Resource(name = "positionSortExecutor")
    private ExecutorService positionSortExecutor;

    private static final String FILTER_KEY_PREFIX = "filter_material_%s_%s";

    private static final String subjectTemplate = "【首页金刚位活动自动下线周知】%s活动ctr不达标自动下线";

    private static final String contentTemplate = "hi，您的%s活动由于ctr不达标已被自动下线，请及时优化素材后沟通重新上线。\n" +
            "ctr标准：%s\n" +
            "该活动T-1天ctr：%s\n" +
            "详细运营规则：https://wiki.corp.qunar.com/pages/viewpage.action?pageId=767601716\n" +
            "如有问题请联系chunfang.zhang，meizhu.chong";

    @QMapConfig(value = "pos_activity_config.properties", key = "ctr_offline_count", defaultValue = "3")
    private int ctrOfflineCount;

    @QMapConfig(value = "pos_activity_config.properties", key = "ctr_offline_expire", defaultValue = "30")
    private int ctrOfflineExpire;

    @QMapConfig(value = "pos_activity_config.properties", key = "query_ctr_tag_name", defaultValue = "project_other_yka_jumurl_ctr_3day")
    private String ctrTagName;


    @Override
    public ResourceResult<FourGraphOneTextVo> render(List<JSONObject> jsonObjectList, ResourcePositionDomain resourcePositionDomain, UserRequestContext userRequestContext, PositionStrategyContext.ResultInfo resultInfo) throws ServiceException {

        ResourceResult<FourGraphOneTextVo> result = new ResourceResult<>();
        result.setType(CardTypeEnum.RESOURCE);
        result.setBackUp(false);
        this.coupon(jsonObjectList, userRequestContext, resultInfo, result);

        List<FourGraphOneTextVo> fourGraphOneTextVos = jsonObjectList.stream().map(vo -> JsonUtils.fromJson(vo.toJSONString(), FourGraphOneTextVo.class)).collect(Collectors.toList());
        if (resultInfo != null) {
            // 给自动化投放的素材跳转链接加，&resourceCoe=端+code码，用于统计不同素材跳转同意落地页的情况
            if (resultInfo.getFinalStrategyHistoryDomain() != null && PutInEnum.AUTO.getCode().equals(resultInfo.getFinalActivityHistoryDomain().getAutomatic())) {
                fourGraphOneTextVos.forEach(s -> s.setJumpUrl(s.getJumpUrl() + "&resourceCode=" + resourcePositionDomain.getCode()));
            }
            if ("yaoKaRightOne".equals(resourcePositionDomain.getCode())) {
                for (FourGraphOneTextVo fourGraphOneTextVo : fourGraphOneTextVos) {
                    fourGraphOneTextVo.setAbTest(resultInfo.getAbTestHits());
                }
            }
        }
        // 进行ctr排序
        fourGraphOneTextVos = ctrSort(fourGraphOneTextVos, resultInfo);
        result.setSourceMaterial(fourGraphOneTextVos);
        return result;
    }

    @Override
    public String getTypeCode() {
        return ResourceTypeEnum.FOUR_GRAPH_ONE_TEXT.getCode();
    }

    /**
     * ctr排序
     *
     * @param fourGraphOneTextVos 四图一文
     * @param resultInfo          策略匹配结果
     */
    private List<FourGraphOneTextVo> ctrSort(List<FourGraphOneTextVo> fourGraphOneTextVos, PositionStrategyContext.ResultInfo resultInfo) {
        try {
            // 判断是否为空
            if (resultInfo == null) {
                QMonitor.recordOne("ctr_sort_result_info_is_null");
                return fourGraphOneTextVos;
            }
            // 是否需要排序
            Map<String, String> tagMap = needCtrSort(fourGraphOneTextVos, resultInfo);
            if (MapUtils.isEmpty(tagMap)) {
                QMonitor.recordOne("ctr_sort_not_need_sort");
                return fourGraphOneTextVos;
            }
            // 过滤并且排序
            return filterAndSort(fourGraphOneTextVos, resultInfo, tagMap);
        } catch (Exception e) {
            log.error("ctr_sort_error, vos:{}", JsonUtils.toJson(fourGraphOneTextVos), e);
            QMonitor.recordOne("ctr_sort_error");
        }
        return fourGraphOneTextVos;
    }

    /**
     * 判断是否需要ctr排序
     *
     * @param fourGraphOneTextVos 四图一文
     * @param resultInfo          策略匹配结果
     * @return <md5跳转连接，ctr>
     */
    private Map<String, String> needCtrSort(List<FourGraphOneTextVo> fourGraphOneTextVos, PositionStrategyContext.ResultInfo resultInfo) {
        // 素材只有一个不排序
        if (fourGraphOneTextVos.size() <= 1) {
            QMonitor.recordOne("ctr_sort_material_only_one");
            return null;
        }
        // 是否配置了ctr排序
        PositionStrategyContext.CtrSortInfo ctrSortInfo = resultInfo.getCtrSortInfo();
        if (ctrSortInfo == null || !ctrSortInfo.getIsSort()) {
            QMonitor.recordOne("ctr_sort_not_configure");
            return null;
        }
        // 跳转连接md5
        List<String> titleList = fourGraphOneTextVos.stream()
                .map(vo -> MD5Utils.md5(vo.getJumpUrl()))
                .collect(Collectors.toList());
        // 获取三天ctr
        Map<String, String> tagMap = tagInvoker.queryTags(titleList, ctrTagName);
        if (MapUtils.isEmpty(tagMap)) {
            log.info("ctr_sort_tag_result_is_null, titleList:{}", JsonUtils.toJson(titleList));
            QMonitor.recordOne("ctr_sort_tag_result_is_null");
            return null;
        }
        // 有ctr未出也不排序
        long count = tagMap.keySet().stream().filter(key -> StringUtils.isNotBlank(tagMap.get(key))).count();
        if (count != fourGraphOneTextVos.size()) {
            log.info("ctr_sort_configure_daily_updates, titleList:{}", JsonUtils.toJson(titleList));
            QMonitor.recordOne("ctr_sort_configure_daily_updates");
            return null;
        }
        return tagMap;
    }

    /**
     * 过滤并且排序
     *
     * @param fourGraphOneTextVos 四图一文
     * @param resultInfo          策略匹配结果
     * @param tagMap              <md5跳转连接，ctr>
     * @return 过滤和排序后的四图一文
     */
    private List<FourGraphOneTextVo> filterAndSort(List<FourGraphOneTextVo> fourGraphOneTextVos, PositionStrategyContext.ResultInfo resultInfo, Map<String, String> tagMap) {
        // 获取ctr配置
        PromoteActivityStrategyHistoryDomain strategy = resultInfo.getFinalStrategyHistoryDomain();
        PositionStrategyContext.CtrSortInfo ctrSortInfo = resultInfo.getCtrSortInfo();
        Integer version = strategy.getActivityVersion();
        Double threshold = ctrSortInfo.getThreshold();
        List<String> subjectList = ctrSortInfo.getSubjectList();
        // 按照ctr排序
        List<FourGraphOneTextVo> temp = fourGraphOneTextVos.stream().sorted(Comparator.comparing(vo -> {
            String jumpUrl = vo.getJumpUrl();
            String jumpUrlMd5 = MD5Utils.md5(jumpUrl);
            String ctr = tagMap.get(jumpUrlMd5);
            return sortMaterial(jumpUrl, ctr);
        }, Comparator.reverseOrder())).collect(Collectors.toList());
        // 滤三天不达标
        fourGraphOneTextVos = temp.stream().filter(vo -> {
            String jumpUrl = vo.getJumpUrl();
            String jumpUrlMd5 = MD5Utils.md5(jumpUrl);
            String ctr = tagMap.get(jumpUrlMd5);
            return filterMaterial(vo, ctr, threshold, subjectList, version);
        }).collect(Collectors.toList());
        // ctr都不达标，返回前天最高
        if (CollectionUtils.isEmpty(fourGraphOneTextVos)) {
            return Lists.newArrayList(temp.get(0));
        }
        return fourGraphOneTextVos;
    }

    /**
     * 过滤素材
     *
     * @param vo        四图一文
     * @param ctrStr    最近三天的ctr
     * @param threshold ctr下线阈值
     * @return true：保留，false：过滤
     */
    private boolean filterMaterial(FourGraphOneTextVo vo, String ctrStr, Double threshold, List<String> subjectList, Integer version) {
        String jumpUrl = vo.getJumpUrl();
        String redisKey = String.format(FILTER_KEY_PREFIX, version, MD5Utils.md5(jumpUrl));
        // 素材是否下线
        if (redisManager.exists(redisKey)) {
            log.info("filter_material_offline, jumpUrl:{}, ctr:{}", jumpUrl, ctrStr);
            QMonitor.recordOne("filter_material_offline");
            return false;
        }
        // json转换对象
        CtrCvrData ctrCvrData = JsonUtils.fromJson(ctrStr, CtrCvrData.class);
        if (ctrCvrData == null) {
            log.info("filter_ctr_json_parse_error, jumpUrl:{}, ctr:{}", jumpUrl, ctrStr);
            QMonitor.recordOne("filter_ctr_json_parse_error");
            return true;
        }
        // 切分成3天ctr
        List<String> ctrStrList = SPLITTER_COMMA.splitToList(ctrCvrData.getUctr());
        if (CollectionUtils.isEmpty(ctrStrList)) {
            log.info("filter_material_ctr_list_is_empty, jumpUrl:{}, ctr:{}", jumpUrl, ctrStr);
            QMonitor.recordOne("filter_material_ctr_list_is_empty");
            return true;
        }
        // ctr三天低于阈值下线并发送邮件
        List<Double> ctrIntList = ctrStrList.stream().map(Double::valueOf).collect(Collectors.toList());
        if (ctrIntList.stream().filter(ctr -> ctr < threshold).count() >= ctrOfflineCount) {
            redisManager.setex(redisKey, 60 * 60 * 24 * ctrOfflineExpire, "1");
            log.info("filter_material_ctr_less_threshold, jumpUrl:{}, ctr:{}", jumpUrl, ctrStr);
            QMonitor.recordOne("filter_material_ctr_less_threshold");
            CompletableFuture.runAsync(() -> sendEmail(vo, ctrIntList, threshold, subjectList), positionSortExecutor);
            return false;
        }
        return true;
    }

    /**
     * 排序素材
     *
     * @param jumpUrl 跳转连接
     * @param ctrStr  最近三天的ctr
     * @return 最近一天ctr的值
     */
    private Double sortMaterial(String jumpUrl, String ctrStr) {
        // json转换对象，为空排到最后
        CtrCvrData ctrCvrData = JsonUtils.fromJson(ctrStr, CtrCvrData.class);
        if (ctrCvrData == null) {
            log.info("filter_ctr_json_parse_error, title:{}, ctr:{}", jumpUrl, ctrStr);
            QMonitor.recordOne("filter_ctr_json_parse_error");
            return 0.0;
        }
        // 切分3天ctr，取最近一天的值
        List<String> ctrStrList = SPLITTER_COMMA.splitToList(ctrCvrData.getUctr());
        List<Double> ctrIntList = ctrStrList.stream().map(Double::valueOf).collect(Collectors.toList());
        return ctrIntList.get(0);
    }

    /**
     * 发送邮件
     *
     * @param vo          四图一文
     * @param ctrIntList  最近三天的ctr
     * @param threshold   ctr下线阈值
     * @param subjectList 收件人邮箱
     */
    private void sendEmail(FourGraphOneTextVo vo, List<Double> ctrIntList, Double threshold, List<String> subjectList) {
        // 构建邮件信息
        String subTitle = vo.getSubTitle();
        String subject = String.format(subjectTemplate, subTitle);
        String content = String.format(contentTemplate, subTitle, threshold, ctrIntList.get(0));
        // 进行邮件发送
        EmailParam param = EmailParam.builder()
                .subject(subject)
                .toEmails(subjectList)
                .content(content).build();
        emailInvoker.sendEmail(param);
    }
}
