package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.data.user.api.bean.ResponseUserTagVO;
import com.qunar.flight.data.user.api.bean.UserTagParams;
import com.qunar.flight.data.user.api.bean.UserTagVO;
import com.qunar.flight.data.user.api.service.IUserTagService;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.model.TagInfoResp;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;



/**
 * 用户标签invoker（根据用户标签发券）
 *
 * @author xiaokai.lin
 * @date 2023/5/23 15:17
 */
@Slf4j
@Component
public class TagInvoker {

    @Value("${QUERY_TAG_INFO_URL}")
    private String queryTagInfoUrl;

    @QMapConfig(value = "invoker.properties", key = "query_tag_info_timeout", defaultValue = "1000")
    private static long queryTagInfoTimeout;

    @QMapConfig(value = "resource.properties", key = "tag_white_map", defaultValue = "")
    public static Map<String, String> tagWhiteMap;

    @DubboReference(version = "1.0.0", registry = "tag", id = "iUserTagService", check = false, timeout = 500, cluster = "failfast")
    private IUserTagService iUserTagService;

    /**
     * 查询用户标签
     */
    public String queryTag(String tagKey, String tagName) throws ServiceException {
        // 标签白名单
        if (MapUtils.isNotEmpty(tagWhiteMap) && tagWhiteMap.containsKey(tagKey)) {
            return tagWhiteMap.get(tagKey);
        }
        // 校验userName
        if (StringUtils.isBlank(tagKey) || StringUtils.isBlank(tagName)) {
            log.info("query_user_tag_key_name_empty, tagKey={}, tagName={}", tagKey, tagName);
            QMonitor.recordOne("query_user_tag_key_name_empty");
            return null;
        }
        // 调用画像平台
        UserTagParams userTagParams = new UserTagParams();
        userTagParams.setKey(tagKey);
        userTagParams.setColumnNames(Lists.newArrayList(tagName));
        long start = System.currentTimeMillis();
        try {
            UserTagVO userTagVO = iUserTagService.fetchUserTag(userTagParams);
            log.info("new_user_tag_result, tagKey:{}, param:{},result:{}", tagKey, JsonUtils.toJson(userTagParams), JsonUtils.toJson(userTagVO));
            // tag接口报错直接返回成未知
            if (userTagVO == null || !userTagVO.getRet() || userTagVO.getErrcode() != 0) {
                QMonitor.recordOne("new_user_tag_res_err");
                log.info("new_user_tag_res_err,tagKey:{}", tagKey);
                throw new ServiceException(ErrorEnum.DUBBO_INVOKER_ERROR.getCode(), ErrorEnum.DUBBO_INVOKER_ERROR.getMessage());
            }
            if (userTagVO.getUserTagInfo() == null) {
                return null;
            }
            return userTagVO.getUserTagInfo().getUserTagMap().get(tagName);
        } catch (Exception e) {
            QMonitor.recordOne("iUserTagService_fetchUserTag_exception");
            log.error("IUserTagService.fetchUserTag error, userTagParams:{}", JsonUtils.toJson(userTagParams), e);
            throw e;
        } finally {
            QMonitor.recordQuantile("queryTag_result", System.currentTimeMillis() - start);
        }

    }

    /**
     * 多个key批量查询标签
     * @param tagKeys 标签名
     * @param tagName 用户信息
     * @return        <标签名，标签值>
     */
    public Map<String, String> queryTags(List<String> tagKeys, String tagName) {
        long start = System.currentTimeMillis();
        try {
            // 校验用户信息
            if (CollectionUtils.isEmpty(tagKeys) || StringUtils.isBlank(tagName)) {
                QMonitor.recordOne("query_tags_param_is_empty");
                return null;
            }
            // 调用画像平台
            UserTagParams userTagParams = new UserTagParams();
            userTagParams.setKeys(tagKeys);
            userTagParams.setColumnNames(Lists.newArrayList(tagName));
            ResponseUserTagVO userTagVO = iUserTagService.batchFetchUserTag(userTagParams);
            log.info("query_tags_result, param:{}, result:{}", JsonUtils.toJson(userTagParams), JsonUtils.toJson(userTagVO));
            // 判断返回是否为空
            if (userTagVO == null || !userTagVO.getRet() || userTagVO.getErrcode() != 0) {
                log.info("query_tags_result_is_null, tagKey:{}", JsonUtils.toJson(tagKeys));
                QMonitor.recordOne("query_tags_result_is_null");
                return null;
            }
            // 判断数据是否为空
            Map<String, Map<String, String>> data = userTagVO.getData();
            if (MapUtils.isEmpty(data)) {
                log.info("query_tags_data_is_null, tagKey:{}", JsonUtils.toJson(tagKeys));
                QMonitor.recordOne("query_tags_data_is_null");
                return null;
            }
            return data.keySet().stream().filter(key -> MapUtils.isNotEmpty(data.get(key)))
                    .collect(Collectors.toMap(key -> key, key -> data.get(key).get(tagName)));
        } catch (Exception e) {
            log.error("query_tags_error, name:{}", tagName, e);
            QMonitor.recordOne("query_tags_error");
        } finally {
            QMonitor.recordQuantile("query_tags_total_time", System.currentTimeMillis() - start);
        }
        return null;
    }

    /**
     * 通过标签编码查询标签信息
     * @param tagCode 标签编码
     * @return        标签信息
     */
    public TagInfoResp.TagData queryTagInfo(String tagCode) {
        try {
            // 构建参数
            Map<String, String> param = Maps.newHashMap();
            param.put("appCode", CommonConstant.APP_CODE);
            param.put("tagCode", tagCode);
            // 调用接口
            String url = AsyncHttpUtil.getUrlAppendParams(queryTagInfoUrl, param);
            String response = AsyncHttpUtil.syncGet(url, "query_tag_info", queryTagInfoTimeout);
            // 解析返回
            TagInfoResp tagInfoResp = JsonUtils.fromJson(response, TagInfoResp.class);
            if (tagInfoResp == null || tagInfoResp.getStatus() != 0) {
                log.error("query_tag_info_parse_error, resp:{}", response);
                QMonitor.recordOne("query_tag_info_parse_error");
                return null;
            }
            return tagInfoResp.getData();
        } catch (Exception e) {
            log.error("query_tag_info_error, tagCode:{}", tagCode, e);
            QMonitor.recordOne("query_tag_info_error");
        }
        return null;
    }
}
