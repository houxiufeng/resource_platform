package com.qunar.marketing.resource.platform.position.handler.es;

import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.enums.ESIndexEnum;
import com.qunar.marketing.resource.platform.common.util.ElasticSearchUtils;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashBoardExposureDetailDto;
import com.qunar.marketing.resource.platform.position.model.param.MaterialDashBoardExposureParam;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.query.TermQueryBuilder;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.Cardinality;
import org.elasticsearch.search.aggregations.metrics.CardinalityAggregationBuilder;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

@Component
@Slf4j
public class MaterialDashboardDetailEsHandler {
    @Resource(name = "restHighLevelClient")
    private RestHighLevelClient restHighLevelClient;

    /**
     * 查询 折线图 pv uv
     */
    public MaterialDashBoardExposureDetailDto queryExposureData(List<String> queryTimeRangeList, MaterialDashBoardExposureParam materialDashBoardExposureParam) {
        List<String> xData = Lists.newArrayList();
        List<Long> yData = Lists.newArrayList();
        String uniqueKey = materialDashBoardExposureParam.getStrategyId() + "_" + materialDashBoardExposureParam.getVersion();
        //构造SearchSourceBuilder
        SearchSourceBuilder searchSourceBuilder = buildSearchSourceBuilder(uniqueKey);

        // 查询每个索引获取uv pv
        for (String queryTime : queryTimeRangeList) {
            // 查询es
            String indexName = CommonConstant.UNDERLINE_JOINER.join(ESIndexEnum.MATERIAL_DASHBOARD.getIndexName(), queryTime).intern();

            // 判断索引是否存在
            if (!ElasticSearchUtils.isExistIndex(restHighLevelClient, indexName)) {
                xData.add(queryTime);
                yData.add(0L);
                log.info("query_exposure_data_es_index_is_not_exist,indexName={},param={}", indexName, JsonUtils.toJson(materialDashBoardExposureParam));
                QMonitor.recordOne("query_exposure_data_es_index_is_not_exist");
                continue;
            }

            // 索引存在
            SearchResponse response = ElasticSearchUtils.searchDocument(restHighLevelClient, indexName, searchSourceBuilder);
            if (Objects.isNull(response)) {
                xData.add(queryTime);
                yData.add(0L);
                log.info("query_exposure_data_es_response_null,param={}", JsonUtils.toJson(materialDashBoardExposureParam));
                QMonitor.recordOne("query_exposure_data_es_response_null");
                continue;
            }

            // 解析查询结果
            resolveExposureData(queryTime, materialDashBoardExposureParam.getType(), response, yData, xData);
        }

        //构造返回值
        MaterialDashBoardExposureDetailDto materialDashBoardExposureDetailDto = new MaterialDashBoardExposureDetailDto();
        materialDashBoardExposureDetailDto.setXData(xData);
        materialDashBoardExposureDetailDto.setYData(yData);
        return materialDashBoardExposureDetailDto;
    }

    /**
     * 解析查询结果
     */
    private void resolveExposureData(String queryTime, String type, SearchResponse response, List<Long> yData, List<String> xData) {
        Terms uniqueKeyAggsTerms = response.getAggregations().get("uniqueKeyAggs");
        List<? extends Terms.Bucket> uniqueKeyAggsBuckets = uniqueKeyAggsTerms.getBuckets();
        if (CollectionUtils.isEmpty(uniqueKeyAggsBuckets)) {
            xData.add(queryTime);
            yData.add(0L);
            return;
        }
        // 获取 pv uv
        Terms.Bucket uniqueKeyAggsBucket = uniqueKeyAggsBuckets.get(0);
        Cardinality uvAggs = uniqueKeyAggsBucket.getAggregations().get("uvAggs");
        long pvCount = uniqueKeyAggsBucket.getDocCount();
        long uvCount = uvAggs.getValue();

        // 通过type 构造返回值
        if (type.equals("exposurePV")) {
            yData.add(pvCount);
        } else if (type.equals("exposureUV")) {
            yData.add(uvCount);
        }
        xData.add(queryTime);
    }

    private SearchSourceBuilder buildSearchSourceBuilder(String uniqueKey) {
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();

        // 构建唯一key的查询条件
        TermQueryBuilder uniqueKeyQuery = QueryBuilders.termQuery("uniqueKey", uniqueKey);

        // 构建布尔查询
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery().filter(uniqueKeyQuery);

        // 添加聚合
        TermsAggregationBuilder uniqueKeyAggs = AggregationBuilders.terms("uniqueKeyAggs").field("uniqueKey");
        CardinalityAggregationBuilder uvAggs = AggregationBuilders.cardinality("uvAggs").field("uid");
        uniqueKeyAggs.subAggregation(uvAggs);

        // 通过策略id、version只查看聚合信息 size = 0
        searchSourceBuilder.size(0);
        searchSourceBuilder.query(boolQuery);
        searchSourceBuilder.aggregation(uniqueKeyAggs);
        return searchSourceBuilder;
    }
}
