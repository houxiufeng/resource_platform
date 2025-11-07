package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.AdvertBannerResp;
import com.qunar.marketing.resource.platform.position.engine.enums.OperationSystemEnum;
import com.qunar.marketing.ucenter.big.cross.api.model.CommonParam;
import com.qunar.mobile.commons.util.ClientInfoUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.common.URL;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * dsp广告接口
 * @author xiaokai.lin
 * @date 2024/6/13 20:16
 */
@Slf4j
@Component
public class DspAdvertInvoker {

    @Resource(name = "commonExecutor")
    private ExecutorService commonExecutor;

    private static final String CLICK_URL_PREFIX = "hy/url?url=";

    private static final String CLICK_URL_SUFFIX = "&type=browser";

    private static final String ADR_E_PARAM = "adid=%s&imei=%s&net=%s";

    private static final String IOS_E_PARAM = "openudid=%s&idfa=%s&net=%s";

    private static final Pattern IMAGE_URL_PATTERN = Pattern.compile("^imageURL=(\\S+)", Pattern.MULTILINE);

    private static final Pattern CLICK_URL_PATTERN = Pattern.compile("^clickURL=(\\S+)", Pattern.MULTILINE);

    private static final Pattern MONITOR_URL_PATTERN = Pattern.compile("^monitorURL=(\\S+)", Pattern.MULTILINE);

    private static final String IOS_USER_AGENT = "QunariPhone_Cook_CM/4.10.18.18282 CFNetwork/811.5.4 Darwin/16.7.0";

    private static final String ANDROID_USER_AGENT = "Dalvik/2.1.0 (Linux; U; Android 7.0; HUAWEI CAZ-AL10 Build/HUAWEICAZ-AL10)";

    @QMapConfig(value = "invoker.properties", key = "get_advert_banner_url", defaultValue = "https://qde.qunar.com/html.ng/chan=hcp&pg=home&plateform=app&pos=top&site=app.qunar&type=enter_img")
    private static String getAdvertBannerUrl;

    @QMapConfig(value = "invoker.properties", key = "get_advert_banner_timeout", defaultValue = "500")
    private static long getAdvertBannerTimeout;

    @QMapConfig(value = "invoker.properties", key = "get_advert_banner_harmony_e_param", defaultValue = "adid=%s&imei=%s&net=%s")
    private static String advertBannerHarmonyEParam;

    @QMapConfig(value = "invoker.properties", key = "get_advert_banner_harmony_agent", defaultValue = "Dalvik/2.1.0 (Linux; U; Android 7.0; HUAWEI CAZ-AL10 Build/HUAWEICAZ-AL10)")
    private static String advertBannerHarmonyAgent;

    @QMapConfig(value = "invoker.properties", key = "get_advert_banner_harmony_terminal", defaultValue = "android")
    private static String advertBannerHarmonyTerminal;;

    @QMapConfig(value = "invoker.properties", key = "get_advert_banner_switch", defaultValue = "true")
    private static boolean advertBannerSwitch;

    @QMapConfig(value = "invoker.properties", key = "advert_banner_monitor_timeout", defaultValue = "500")
    private static long advertBannerMonitorTimeout;

    /**
     *
     * @param cParam C参
     * @param seq    第几帧
     * @param size   底图尺寸
     * @return       广告banner
     */
    public AdvertBannerResp getAdvertBanner(String cParam, String seq, String size) {
        try {
            // 构建请求参数
            CommonParam commonParam = JsonUtils.fromJson(cParam, CommonParam.class);
            HashMap<String, String> param = Maps.newHashMap();
            HashMap<String, String> headers = Maps.newHashMap();
            buildParam(param, headers, commonParam, seq, size);
            // 调广告接口
            String advertUrl = AsyncHttpUtil.getUrlAppendParams(getAdvertBannerUrl, param).replace("?", "&");
            String resp = AsyncHttpUtil.syncGet(advertUrl, headers, "get_advert_banner", getAdvertBannerTimeout);
            if (StringUtils.isBlank(resp)) {
                log.error("get_advert_banner_resp_blank, cParam:{}", cParam);
                QMonitor.recordOne("get_advert_banner_resp_blank");
                return null;
            }
            // 解析返回值
            AdvertBannerResp advertBannerResp = parseResp(resp, commonParam);
            if (StringUtils.isAnyBlank(advertBannerResp.getImageURL(), advertBannerResp.getClickURL())) {
                log.error("get_advert_banner_resp_parse_error, cParam:{}", cParam);
                QMonitor.recordOne("get_advert_banner_resp_parse_error");
                return null;
            }
            // 调监控链接
            requestMonitorUrl(advertBannerResp.getMonitorUrl());
            return advertBannerResp;
        } catch (Exception e) {
            log.error("get_advert_banner_error, cParam:{}", cParam, e);
            QMonitor.recordOne("get_advert_banner_error");
        }
        return null;
    }


    /**
     * 构建请求参数
     * @param param       请求参数
     * @param headers     请求投
     * @param commonParam C参
     * @param seq         第几帧
     * @param size        底图尺寸
     */
    private void buildParam(Map<String, String> param, Map<String, String> headers, CommonParam commonParam, String seq, String size) {
        // 设置基础值
        param.put("seq", seq);
        param.put("size", size);
        param.put("cParam", buildCParam(commonParam));
        param.put("os_version", commonParam.getOsVersion());
        headers.put("Q-User-Real-IP", commonParam.getIp());
        // 判断所属端
        String netType = commonParam.getNetType();
        if (commonParam.getVid().startsWith(OperationSystemEnum.ADR.getVid())) {
            QMonitor.recordOne("get_advert_banner_build_param_adr");
            String eParam = URL.encode(String.format(ADR_E_PARAM, commonParam.getAdid(), commonParam.getUid(), netType));
            headers.put("User-Agent", ANDROID_USER_AGENT);
            param.put("terminal", "android");
            param.put("e", eParam);
        } else if (commonParam.getVid().startsWith(OperationSystemEnum.HARMONY.getVid())) {
            QMonitor.recordOne("get_advert_banner_build_param_harmony");
            String eParam = URL.encode(String.format(advertBannerHarmonyEParam, commonParam.getAdid(), commonParam.getUid(), netType));
            headers.put("User-Agent", advertBannerHarmonyAgent);
            param.put("terminal", advertBannerHarmonyTerminal);
            param.put("e", eParam);
        } else {
            QMonitor.recordOne("get_advert_banner_build_param_ios");
            String eParam = URL.encode(String.format(IOS_E_PARAM, commonParam.getAid(), commonParam.getIdfa(), netType));
            headers.put("User-Agent", IOS_USER_AGENT);
            param.put("terminal", "ios");
            param.put("e", eParam);
        }
    }

    /**
     * 构建C参
     * @param commonParam C参数
     * @return            C参数
     */
    private static String buildCParam(CommonParam commonParam) {
        Map<String,Object> eParam = new HashMap<>();
        eParam.put("uid", commonParam.getUid());
        eParam.put("gid", commonParam.getGid());
        eParam.put("vid", commonParam.getVid());
        eParam.put("un", commonParam.getUn());
        eParam.put("lat", commonParam.getLat());
        eParam.put("lgt", commonParam.getLgt());
        eParam.put("pid", commonParam.getPid());
        return URL.encode(JsonUtils.toJson(eParam));
    }

    /**
     * 解析返回值
     * @param resp        返回值
     * @param commonParam C参
     * @return            广告banner
     */
    private AdvertBannerResp parseResp(String resp, CommonParam commonParam) {
        // 获取底图
        AdvertBannerResp dspAdvertResp = new AdvertBannerResp();
        Matcher matcher = IMAGE_URL_PATTERN.matcher(resp);
        if (matcher.find()) {
            dspAdvertResp.setImageURL(matcher.group(1));
        }
        // 获取跳转
        matcher = CLICK_URL_PATTERN.matcher(resp);
        if (matcher.find()) {
            String clickURL = matcher.group(1);
            String vid = commonParam.getVid();
            String pid = commonParam.getPid();
            String schemeProtocol = ClientInfoUtil.getSchemeProtocol(vid, pid);
            dspAdvertResp.setClickURL(schemeProtocol + CLICK_URL_PREFIX + URL.encode(clickURL) + CLICK_URL_SUFFIX);
        }
        // 获取监控链接
        matcher = MONITOR_URL_PATTERN.matcher(resp);
        if (matcher.find()) {
            dspAdvertResp.setMonitorUrl(matcher.group(1));
        }
        return dspAdvertResp;
    }

    /**
     * 请求监控链接
     * @param monitorUrl 监控链接
     */
    private void requestMonitorUrl(String monitorUrl) {
        if (!advertBannerSwitch) {
            return;
        }
        if (StringUtils.isBlank(monitorUrl)) {
            QMonitor.recordOne("request_monitor_null_blank");
            return;
        }
        CompletableFuture.runAsync(() -> {
            List<String> monitorUrls = SPLITTER_COMMA.omitEmptyStrings().trimResults().splitToList(monitorUrl);
            monitorUrls.forEach(url -> AsyncHttpUtil.syncGet(url, null, "advert_banner_monitor", advertBannerMonitorTimeout));
        }, commonExecutor);
    }
}
