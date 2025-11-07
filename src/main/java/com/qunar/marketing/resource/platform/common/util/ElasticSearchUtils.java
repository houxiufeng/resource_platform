package com.qunar.marketing.resource.platform.common.util;

import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.rest.RestStatus;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLIT_COMMA;

@Component
@Slf4j
public class ElasticSearchUtils {

    /**
     * 查看索引是否存在
     * @return true存在 false不存在
     */
    public static boolean isExistIndex(RestHighLevelClient client, String indexName) {
        GetIndexRequest getIndexRequest = new GetIndexRequest(indexName);
        try {
            boolean isExists = client.indices().exists(getIndexRequest, RequestOptions.DEFAULT);
            QMonitor.recordOne("resource_platform_judge_index_exist_",ImmutableMap.of("result",String.valueOf(isExists)));
            return isExists;
        } catch (Exception e) {
            log.error("resource_platform_judge_index_exist_error,indexName={}", indexName, e);
            QMonitor.recordOne("resource_platform_judge_index_exist_error");
            return false;
        }
    }

    /**
     * 删除索引
     */
    public static void deleteIndex(RestHighLevelClient client, String indexName) {
        DeleteIndexRequest deleteIndexRequest = new DeleteIndexRequest(indexName);
        try {
            client.indices().delete(deleteIndexRequest, RequestOptions.DEFAULT);
        } catch (Exception e) {
            log.error("resource_platform_delete_index_error,indexName={}", indexName, e);
            QMonitor.recordOne("resource_platform_delete_index_error");
        }
    }

    /**
     * 添加文档
     *
     * @param client    es客户端
     * @param indexName 索引
     * @param object    要存入的值
     * @Param 超时时间
     */
    public static Boolean addDocument(RestHighLevelClient client, String indexName, Object object, Long millis) {
        //创建索引请求
        IndexRequest request = new IndexRequest(indexName);
        // 数据转换成json 放入请求
        String jsonStr = JsonUtils.toJson(object);
        if (StringUtils.isBlank(jsonStr)) {
            log.error("添加文档序列化对象失败,object={}",object.toString());
            QMonitor.recordOne("material_dashboard_json_object_error");
            return false;
        }
        request.source(jsonStr, XContentType.JSON);
        // 设置超时时间
        if (millis != null) {
            request.timeout(TimeValue.timeValueMillis(millis));
        }
        //将请求发出去,获取响应结果
        IndexResponse indexResponse = null;
        try {
            indexResponse = client.index(request, RequestOptions.DEFAULT);
            boolean addResult = indexResponse.status().equals(RestStatus.CREATED);
            QMonitor.recordOne("resource_platform_add_", ImmutableMap.of("addResult",String.valueOf(addResult)));
            return addResult;
        } catch (Exception e) {
            log.error("resource_platform_add_es_doc_error,indexName={}", indexName, e);
            QMonitor.recordOne("resource_platform_add_es_doc_error");
            return false;
        }
    }

    /**
     * 查询索引
     */
    public static SearchResponse searchDocument(RestHighLevelClient client, String indexName, SearchSourceBuilder searchSourceBuilder) {
        SearchRequest searchRequest = new SearchRequest(indexName);
        searchRequest.source(searchSourceBuilder);
        SearchResponse searchResponse = null;
        // 执行搜索请求
        try {
            searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
        } catch (Exception e) {
            log.error("resource_platform_search_doc_error,indexName={}", indexName, e);
            QMonitor.recordOne("resource_platform_search_doc_error");
            return null;
        }
        return searchResponse;
    }

    /**
     * 反序列化：将es中的命中结果hits转换为Java对象
     */
    public static <T> List<T> deserialization(SearchHit[] hits, Class<T> clazz, String indexName) {
        return Arrays.stream(hits).map(hit -> {
            T obj = null;
            try {
                obj = JsonUtils.toBean(hit.getSourceAsString(), clazz);
            } catch (Exception e) {
                log.error("resource_platform_deserialization_error,indexName={}", indexName, e);
                QMonitor.recordOne("resource_platform_deserialization_error");
            }
            return obj;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }
}
