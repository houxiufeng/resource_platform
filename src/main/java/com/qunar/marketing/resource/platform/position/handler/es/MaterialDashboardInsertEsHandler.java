package com.qunar.marketing.resource.platform.position.handler.es;

import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.enums.ESIndexEnum;
import com.qunar.marketing.resource.platform.common.util.ElasticSearchUtils;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.model.doc.MaterialDashboardDoc;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashboardMqDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLIT_COMMA;

@Component
@Slf4j
public class MaterialDashboardInsertEsHandler {
    @Resource(name = "restHighLevelClient")
    private RestHighLevelClient restHighLevelClient;

    public void insertDoc(String jsonStr) {
        long startTime = System.currentTimeMillis();
        try {
            if (StringUtils.isBlank(jsonStr)) {
                QMonitor.recordOne("material_dashboard_mq_message_null");
                return;
            }
            MaterialDashboardDoc materialDashboardDoc = buildMaterialDashboardDoc(jsonStr);
            if (Objects.isNull(materialDashboardDoc)) {
                QMonitor.recordOne("material_dashboard_build_doc_null");
                return;
            }
            String indexName = CommonConstant.UNDERLINE_JOINER.join(ESIndexEnum.MATERIAL_DASHBOARD.getIndexName(), JodaTimeUtils.getCurrentDate()).intern();
            Boolean insertResult = ElasticSearchUtils.addDocument(restHighLevelClient, indexName, materialDashboardDoc, null);
            // 记录插入成功失败数量
            QMonitor.recordOne("material_dashboard_data_insert", ImmutableMap.of("result", String.valueOf(insertResult)));
        } catch (Exception e) {
            log.error("素材看板数据插入es异常, json={}", jsonStr, e);
            QMonitor.recordOne("material_dashboard_data_insert_error");
        } finally {
            QMonitor.recordQuantile("material_dashboard_data_insert", System.currentTimeMillis() - startTime);
        }
    }

    private MaterialDashboardDoc buildMaterialDashboardDoc(String param) {
        MaterialDashboardMqDto materialDashboardMqDto = JsonUtils.fromJson(param, MaterialDashboardMqDto.class);
        if (Objects.isNull(materialDashboardMqDto)) {
            return null;
        }
        MaterialDashboardDoc materialDashboardDoc = new MaterialDashboardDoc();
        // 校验
        try {
            Long strategyId = materialDashboardMqDto.getResultInfo().getOriginActivityStrategy().getId();
            Integer version = materialDashboardMqDto.getResultInfo().getFinalActivityHistoryDomain().getVersion();
            materialDashboardDoc.setUniqueKey(strategyId + "_" + version);
            materialDashboardDoc.setStrategyId(strategyId);
            materialDashboardDoc.setVersion(version);
            materialDashboardDoc.setUid(materialDashboardMqDto.getUid());
            materialDashboardDoc.setResourceName(materialDashboardMqDto.getResourceName());
            materialDashboardDoc.setResourceCode(materialDashboardMqDto.getResultInfo().getFinalActivityHistoryDomain().getResourceCode());
            materialDashboardDoc.setActivityName(materialDashboardMqDto.getResultInfo().getFinalActivityHistoryDomain().getName());
            materialDashboardDoc.setActivityCode(materialDashboardMqDto.getResultInfo().getFinalActivityHistoryDomain().getCode());

            materialDashboardDoc.setInsertTime(JodaTimeUtils.getCurrentTime());
            materialDashboardDoc.setUpdateTime(JodaTimeUtils.format(materialDashboardMqDto.getResultInfo().getOriginActivityStrategy().getUpdateTime()));

            //解析策略条件中 业务线 身份 ab tagger
            PromoteActivityStrategyHistoryDomain originActivityStrategy = materialDashboardMqDto.getResultInfo().getOriginActivityStrategy();
            resolveCrowd(materialDashboardDoc, originActivityStrategy.getCrowdConfig());

            //解析策略条件中 底图+副标题
            String contentConfig = materialDashboardMqDto.getResultInfo().getOriginActivityStrategy().getContentConfig();
            if (contentConfig != null) {
                JavaType javaType = JsonUtils.buildCollectionType(List.class, MaterialDashboardDoc.ImagePreview.class);
                List<MaterialDashboardDoc.ImagePreview> imagePreviewList = JsonUtils.toBean(contentConfig, javaType);
                materialDashboardDoc.setImagePreviewList(Objects.isNull(imagePreviewList) ? Lists.newArrayList() : imagePreviewList);
            } else {
                materialDashboardDoc.setImagePreviewList(Lists.newArrayList());
            }
        } catch (Exception e) {
            log.error("构建素材看板doc对象异常, param={}", param, e);
            QMonitor.recordOne("build_material_dashboard_doc_error");
            return null;
        }
        return materialDashboardDoc;
    }

    private void resolveCrowd(MaterialDashboardDoc materialDashboardDoc, String crowdConfig) throws IOException {
        List<MaterialDashboardDoc.ExpIdAndBucket> expIdAndBucketsList = Lists.newArrayList();
        List<MaterialDashboardDoc.TagCodeAndMatch> tagCodeAndMatchesList = Lists.newArrayList();
        StringBuilder identity = new StringBuilder(StringUtils.EMPTY);
        StringBuilder businessType = new StringBuilder(StringUtils.EMPTY);
        CrowdCondition condition = JsonUtils.toBean(crowdConfig, CrowdCondition.class);
        if (condition == null) {
            return;
        }
        List<CrowdCondition> crowdConditions = condition.getCrowdConditions().stream().flatMap(x -> x.getCrowdConditions().stream()).collect(Collectors.toList());
        for (CrowdCondition crowdCondition : crowdConditions) {
            String configKey = crowdCondition.getConfigKey();
            ConditionConfig conditionConfig = crowdCondition.getConditionConfig();
            if (("abTest").equals(configKey)) {
                expIdAndBucketsList.add(new MaterialDashboardDoc.ExpIdAndBucket(conditionConfig.getValue1(), conditionConfig.getValue2()));
            }
            if (("tagCode").equals(configKey)) {
                tagCodeAndMatchesList.add(new MaterialDashboardDoc.TagCodeAndMatch(conditionConfig.getValue1(), conditionConfig.getValue3()));
            }
            if (("businessType").equals(configKey)) {
                businessType.append(conditionConfig.getValue1()).append(SPLIT_COMMA);
            }
            if (("identify").equals(configKey)) {
                identity.append(conditionConfig.getValue1()).append(SPLIT_COMMA);
            }
        }
        materialDashboardDoc.setIdentity(identity.toString());
        materialDashboardDoc.setBelongBiz(businessType.toString());
        materialDashboardDoc.setExpIdAndBucketsList(expIdAndBucketsList);
        materialDashboardDoc.setTagCodeAndMatchesList(tagCodeAndMatchesList);
    }

}
