package com.winter.cloud.common.core.config;

import com.winter.cloud.common.core.client.OkHttpCli;
import lombok.Getter;
import lombok.Setter;
import okhttp3.ConnectionPool;
import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * OkHttp 配置（prefix: okhttp）
 * <p>TrustManager / CookieJar 使用具名静态类，避免 {@code @Configuration} CGLIB 增强后匿名内部类 ClassNotFound。</p>
 *
 * @author Damien
 */
@Configuration
@ConfigurationProperties(prefix = "okhttp")
@Getter
@Setter
public class OkHttpConfig {

    private static final Logger log = LoggerFactory.getLogger(OkHttpConfig.class);

    /** cookie 存储 */
    private static final ConcurrentHashMap<String, List<Cookie>> COOKIE_STORE = new ConcurrentHashMap<>();

    /** 连接超时（秒） */
    private Long connectTimeout = 10L;

    /** 读超时（秒） */
    private Long readTimeout = 10L;

    /** 写超时（秒） */
    private Long writeTimeout = 10L;

    /** 连接池最大空闲连接数 */
    private Integer maxIdleConnections = 200;

    /** 连接保活时间（分钟） */
    private Long keepAliveDuration = 5L;

    @Bean
    @ConditionalOnMissingBean
    public X509TrustManager x509TrustManager() {
        return TrustAllX509TrustManager.INSTANCE;
    }

    @Bean
    @ConditionalOnMissingBean
    public SSLSocketFactory sslSocketFactory(X509TrustManager trustManager) {
        try {
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[]{trustManager}, new SecureRandom());
            return sslContext.getSocketFactory();
        } catch (NoSuchAlgorithmException | KeyManagementException e) {
            log.error(e.getMessage(), e);
        }
        return null;
    }

    @Bean
    @ConditionalOnMissingBean
    public ConnectionPool okHttpConnectionPool() {
        return new ConnectionPool(maxIdleConnections, keepAliveDuration, TimeUnit.MINUTES);
    }

    @Bean
    @ConditionalOnMissingBean
    public OkHttpClient okHttpClient(SSLSocketFactory sslSocketFactory, X509TrustManager trustManager,
                                     ConnectionPool okHttpConnectionPool) {
        return new OkHttpClient.Builder()
                .sslSocketFactory(sslSocketFactory, trustManager)
                .retryOnConnectionFailure(false)
                .connectionPool(okHttpConnectionPool)
                .connectTimeout(connectTimeout, TimeUnit.SECONDS)
                .readTimeout(readTimeout, TimeUnit.SECONDS)
                .writeTimeout(writeTimeout, TimeUnit.SECONDS)
                .hostnameVerifier((hostname, session) -> true)
                .cookieJar(HostCookieJar.INSTANCE)
                .build();
    }

    /**
     * 封装客户端；微服务默认不扫描 common.core.client，故以 Bean 注册。
     */
    @Bean
    @ConditionalOnMissingBean
    public OkHttpCli okHttpCli(OkHttpClient okHttpClient) {
        return new OkHttpCli(okHttpClient);
    }

    /** 信任全部证书（内网自签场景）；具名类避免 CGLIB 代理丢匿名内部类 */
    private static final class TrustAllX509TrustManager implements X509TrustManager {
        private static final TrustAllX509TrustManager INSTANCE = new TrustAllX509TrustManager();

        @Override
        public void checkClientTrusted(X509Certificate[] x509Certificates, String s) {
        }

        @Override
        public void checkServerTrusted(X509Certificate[] x509Certificates, String s) {
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }

    private static final class HostCookieJar implements CookieJar {
        private static final HostCookieJar INSTANCE = new HostCookieJar();

        @Override
        public void saveFromResponse(HttpUrl url, List<Cookie> cookies) {
            COOKIE_STORE.put(url.host(), cookies);
        }

        @Override
        public List<Cookie> loadForRequest(HttpUrl url) {
            List<Cookie> cookies = COOKIE_STORE.get(url.host());
            return cookies != null ? cookies : Collections.emptyList();
        }
    }
}
