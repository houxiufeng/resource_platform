package com.qunar.marketing.resource.platform.position.handler.es;

import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.util.ElasticSearchUtils;
import com.qunar.marketing.resource.platform.position.model.ExposurePvUvResult;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashBoardQueryDataDto;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashboardEsDto;
import com.qunar.marketing.resource.platform.position.model.param.MaterialDashBoardListParam;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.Cardinality;
import org.elasticsearch.search.aggregations.metrics.CardinalityAggregationBuilder;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.collapse.CollapseBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLIT_COMMA;

@Component
@Slf4j
public class MaterialDashboardListEsHandler {
    @Resource(name = "restHighLevelClient")
    private RestHighLevelClient restHighLevelClient;

    @QMapConfig(value = "materialDashboard.properties", key = "strategy.size", defaultValue = "100")
    private int strategySize;

    /**
     * 判断索引是否存在
     * @param indexName
     * @return true 存在；false 不存在
     */
    public boolean indexIsExist(String indexName) {
        boolean existIndex = ElasticSearchUtils.isExistIndex(restHighLevelClient, indexName);
        QMonitor.recordOne("material_dashboard_judge_index_is_exist", ImmutableMap.of("result", String.valueOf(existIndex)));
        return existIndex;
    }

    /**
     * 跨索引查询
     */
    public MaterialDashBoardQueryDataDto searchMultipleIndexes(List<String> indexNameList, MaterialDashBoardListParam materialDashBoardParam) {
        // 构造es查询builder
        SearchSourceBuilder searchSourceBuilder = buildSearchSourceBuilder(materialDashBoardParam);

        // 批量查询es 多个索引
        String indexNames = Joiner.on(SPLIT_COMMA).join(indexNameList);
        SearchResponse response = ElasticSearchUtils.searchDocument(restHighLevelClient, indexNames, searchSourceBuilder);
        if (Objects.isNull(response)) {
            log.info("search_multiple_indexes_null,indexNameList={},materialDashBoardParam={}", indexNames, JsonUtils.toJson(materialDashBoardParam));
            QMonitor.recordOne("search_multiple_response_null");
            return null;
        }

        // 解析聚合查询结果
        return resolveResponseList(response, indexNames);
    }

    /**
     * 解析aggs 获取 total pv uv
     */
    private MaterialDashBoardQueryDataDto resolveResponseList(SearchResponse response, String indexNames) {
        MaterialDashBoardQueryDataDto materialDashBoardQueryDataDto = new MaterialDashBoardQueryDataDto();
        HashMap<String, ExposurePvUvResult> exposurePvUvResultMap = Maps.newHashMap();
        // 获取total
        Terms uniqueKeyAggsTerms = response.getAggregations().get("uniqueKeyAggs");
        List<? extends Terms.Bucket> uniqueKeyAggsBuckets = uniqueKeyAggsTerms.getBuckets();
        if (CollectionUtils.isEmpty(uniqueKeyAggsBuckets)) {
            return null;
        }
        int totalCount = uniqueKeyAggsBuckets.size();

        // 解析 hits
        List<MaterialDashboardEsDto> materialDashBoardHits = ElasticSearchUtils.deserialization(response.getHits().getHits(), MaterialDashboardEsDto.class, indexNames);
        if (CollectionUtils.isEmpty(materialDashBoardHits)) {
            return new MaterialDashBoardQueryDataDto(totalCount, Lists.newArrayList());
        }
        // 解析pv uv
        for (Terms.Bucket uniqueKeyAggsBucket : uniqueKeyAggsBuckets) {
            String uniqueKey = uniqueKeyAggsBucket.getKeyAsString();
            Cardinality uvAggs = uniqueKeyAggsBucket.getAggregations().get("uvAggs");
            Long pv = uniqueKeyAggsBucket.getDocCount();
            Long uv = uvAggs.getValue();
            exposurePvUvResultMap.put(uniqueKey, new ExposurePvUvResult(pv, uv));
        }

        // 给命中的信息设置pv uv;
        materialDashBoardHits.forEach(materialDashboardEsDto -> {
            ExposurePvUvResult exposurePvUvResult = exposurePvUvResultMap.get(materialDashboardEsDto.getUniqueKey());
            materialDashboardEsDto.setExposurePV(exposurePvUvResult.getPv());
            materialDashboardEsDto.setExposureUV(exposurePvUvResult.getUv());
        });
        materialDashBoardQueryDataDto.setTotalCount(totalCount);
        materialDashBoardQueryDataDto.setMaterialDashboardEsDtoList(materialDashBoardHits);
        return materialDashBoardQueryDataDto;
    }

    private SearchSourceBuilder buildSearchSourceBuilder(MaterialDashBoardListParam materialDashBoardParam) {
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        // 构建查询条件
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 添加过滤条件
        if (!"all".equals(materialDashBoardParam.getResourceCode())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("resourceCode", materialDashBoardParam.getResourceCode()));
        }
        if (!"all".equals(materialDashBoardParam.getActivityCode())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("activityCode", materialDashBoardParam.getActivityCode()));
        }

        Optional.ofNullable(materialDashBoardParam.getBelongBiz()).filter(StringUtils::isNotBlank)
                .ifPresent(belongBiz -> boolQueryBuilder.filter(QueryBuilders.matchQuery("belongBiz", belongBiz)));

        Optional.ofNullable(materialDashBoardParam.getExpId()).filter(StringUtils::isNotBlank)
                .ifPresent(exp -> boolQueryBuilder.filter(QueryBuilders.nestedQuery("expIdAndBucketsList", QueryBuilders.matchQuery("expIdAndBucketsList.expId", materialDashBoardParam.getExpId()), ScoreMode.None)));

        Optional.ofNullable(materialDashBoardParam.getBucket()).filter(StringUtils::isNotBlank)
                .ifPresent(bucket -> boolQueryBuilder.filter(QueryBuilders.nestedQuery("expIdAndBucketsList", QueryBuilders.matchQuery("expIdAndBucketsList.buckets", materialDashBoardParam.getBucket()), ScoreMode.None)));

        Optional.ofNullable(materialDashBoardParam.getTagCode()).filter(StringUtils::isNotBlank)
                .ifPresent(TagCode -> boolQueryBuilder.filter(QueryBuilders.nestedQuery("tagCodeAndMatchesList", QueryBuilders.matchQuery("tagCodeAndMatchesList.tagCode", materialDashBoardParam.getTagCode()), ScoreMode.None)));

        Optional.ofNullable(materialDashBoardParam.getTagMatch()).filter(StringUtils::isNotBlank)
                .ifPresent(tagMatch -> boolQueryBuilder.filter(QueryBuilders.nestedQuery("tagCodeAndMatchesList", QueryBuilders.matchQuery("tagCodeAndMatchesList.tagMatch", materialDashBoardParam.getTagMatch()), ScoreMode.None)));

        Optional.ofNullable(materialDashBoardParam.getSubTitle()).filter(StringUtils::isNotBlank)
                .ifPresent(subTitle -> boolQueryBuilder.filter(QueryBuilders.nestedQuery("imagePreviewList", QueryBuilders.matchQuery("imagePreviewList.subTitle", materialDashBoardParam.getSubTitle()), ScoreMode.None)));

        searchSourceBuilder.query(boolQueryBuilder);

        // 添加聚合
        TermsAggregationBuilder uniqueKeyAggs = AggregationBuilders.terms("uniqueKeyAggs").field("uniqueKey").size(strategySize);
        CardinalityAggregationBuilder uvAggs = AggregationBuilders.cardinality("uvAggs").field("uid");
        uniqueKeyAggs.subAggregation(uvAggs);
        searchSourceBuilder.aggregation(uniqueKeyAggs);

        // 设置分页
        int pageStart = (materialDashBoardParam.getPageNum() - 1) * materialDashBoardParam.getPageSize();
        searchSourceBuilder.from(pageStart);
        searchSourceBuilder.size(materialDashBoardParam.getPageSize());

        // 设置排序
        searchSourceBuilder.sort("updateTime", SortOrder.DESC);

        //设置去重
        CollapseBuilder collapseBuilder = new CollapseBuilder("uniqueKey");
        searchSourceBuilder.collapse(collapseBuilder);
        return searchSourceBuilder;
    }
}
