package com.winter.cloud.common.core.client;

import com.winter.cloud.common.core.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Cookie;
import okhttp3.FormBody;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.apache.commons.lang3.exception.ExceptionUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * OkHttp 请求客户端
 *
 * @author Damien
 */
@Slf4j
public class OkHttpCli {

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final MediaType XML = MediaType.parse("application/xml; charset=utf-8");

    private final OkHttpClient okHttpClient;

    public OkHttpCli(OkHttpClient okHttpClient) {
        this.okHttpClient = okHttpClient;
    }

    public OkHttpClient getOkHttpClient() {
        return okHttpClient;
    }

    public List<Cookie> loadForRequest(HttpUrl httpUrl) {
        return okHttpClient.cookieJar().loadForRequest(httpUrl);
    }

    /**
     * 保存 cookie
     */
    public void saveFromResponse(HttpUrl httpUrl, List<Cookie> cookies) {
        okHttpClient.cookieJar().saveFromResponse(httpUrl, cookies);
    }

    /**
     * get 请求
     */
    public String doGet(String url) {
        return doGet(url, null, null);
    }

    /**
     * get 请求
     */
    public String doGet(String url, Map<String, String> params) {
        return doGet(url, params, null);
    }

    /**
     * get 请求
     *
     * @param headers 请求头字段 {k1, v1, k2, v2, ...}
     */
    public String doGet(String url, String[] headers) {
        return doGet(url, null, headers);
    }

    /**
     * get 请求
     *
     * @param headers 请求头字段 {k1, v1, k2, v2, ...}
     */
    public String doGet(String url, Map<String, String> params, String[] headers) {
        StringBuilder sb = new StringBuilder(url);
        if (params != null && !params.isEmpty()) {
            boolean firstFlag = true;
            for (Map.Entry<String, String> entry : params.entrySet()) {
                if (firstFlag) {
                    sb.append("?").append(entry.getKey()).append("=").append(entry.getValue());
                    firstFlag = false;
                } else {
                    sb.append("&").append(entry.getKey()).append("=").append(entry.getValue());
                }
            }
        }

        Request.Builder builder = new Request.Builder();
        if (headers != null && headers.length > 0) {
            if (headers.length % 2 == 0) {
                for (int i = 0; i < headers.length; i = i + 2) {
                    builder.addHeader(headers[i], headers[i + 1]);
                }
            } else {
                log.warn("headers's length[{}] is error.", headers.length);
            }
        }

        Request request = builder.url(sb.toString()).build();
        log.info("do get request and url[{}]", sb);
        return execute(request);
    }

    /**
     * post 表单请求
     */
    public String doPost(String url, Map<String, Object> params, Map<String, String> headerMap) {
        FormBody.Builder builder = new FormBody.Builder();
        if (params != null && !params.isEmpty()) {
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                builder.add(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }

        Request.Builder requestBuilder = new Request.Builder();
        requestBuilder.url(url).post(builder.build());
        if (Objects.nonNull(headerMap) && !headerMap.isEmpty()) {
            headerMap.forEach(requestBuilder::addHeader);
        }
        Request request = requestBuilder.build();
        log.info("do post request and url[{}]", url);
        return execute(request);
    }

    /**
     * post 表单请求
     */
    public String doPost(String url, Map<String, Object> params) {
        return doPost(url, params, null);
    }

    /**
     * post JSON
     */
    public String doPostJson(String url, String json, Map<String, String> headerMap) {
        log.info("do post request and url[{}]", url);
        return executePost(url, json, JSON, headerMap);
    }

    /**
     * post JSON
     */
    public String doPostJson(String url, String json) {
        log.info("do post request and url[{}]", url);
        return executePost(url, json, JSON, null);
    }

    /**
     * post XML
     */
    public String doPostXml(String url, String xml, Map<String, String> headerMap) {
        log.info("do post request and url[{}]", url);
        return executePost(url, xml, XML, headerMap);
    }

    /**
     * post XML
     */
    public String doPostXml(String url, String xml) {
        log.info("do post request and url[{}]", url);
        return executePost(url, xml, XML, null);
    }

    private String executePost(String url, String data, MediaType contentType, Map<String, String> headerMap) {
        RequestBody requestBody = RequestBody.create(contentType, data);
        Request.Builder requestBuilder = new Request.Builder();
        requestBuilder.url(url).post(requestBody);
        if (Objects.nonNull(headerMap) && !headerMap.isEmpty()) {
            headerMap.forEach(requestBuilder::addHeader);
        }
        return execute(requestBuilder.build());
    }

    private String execute(Request request) {
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (response.isSuccessful() && response.body() != null) {
                String respResult = response.body().string();
                log.info("response: {}", respResult);
                return respResult;
            }
        } catch (Exception e) {
            log.error(ExceptionUtils.getStackTrace(e));
            throw new ServiceException(e.getMessage());
        }
        return "";
    }
}
