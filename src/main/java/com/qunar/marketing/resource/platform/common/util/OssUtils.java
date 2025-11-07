package com.qunar.marketing.resource.platform.common.util;

import com.qunar.marketing.resource.platform.common.config.OssConfiguration;
import org.apache.commons.lang3.StringUtils;
import qunar.tc.oss.PutObjectResponse;

import java.io.File;

/**
 * @Author zhongyu.an
 * @Date 2024/1/25 17:09
 * @Desc oss工具类
 */
public class OssUtils {

    private static final String visitBaseUrl = "https://qimgs.qunarzz.com";

    public static String upload(String fileName, File file) {
        PutObjectResponse response = OssConfiguration.getClient().putObject(fileName, file);
        String path = response.getUrl().substring(StringUtils.ordinalIndexOf(response.getUrl(), "/", 3));
        return visitBaseUrl + path;
    }
}
