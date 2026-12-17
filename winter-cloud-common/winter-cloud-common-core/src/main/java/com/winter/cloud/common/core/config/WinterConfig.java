package com.winter.cloud.common.core.config;

import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.winter.cloud.common.core.utils.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Paths;

/**
 * 读取项目相关配置（{@code winter.*}），由 {@link WinterCoreAutoConfiguration} 自动注册。
 * <p>
 * 禁止在字段默认值、枚举构造、类加载阶段读取本配置；路径请在业务方法中按需解析。
 * </p>
 *
 * @author winter
 */
@ConfigurationProperties(prefix = WinterConfig.PREFIX)
public class WinterConfig {

    public static final String PREFIX = "winter";

    /**
     * 项目名称
     */
    private String name;

    /**
     * 版本
     */
    private String version;

    /**
     * 版权年份
     */
    private String copyrightYear;

    /**
     * 上传根路径（Nacos：{@code winter.profile}）
     */
    private String profile;

    /**
     * 获取地址开关
     */
    private boolean addressEnabled;

    /**
     * 验证码类型
     */
    private String captchaType;

    /**
     * AES key
     */
    private String aesKey = "JAD42F6697B038B75";

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getCopyrightYear() {
        return copyrightYear;
    }

    public void setCopyrightYear(String copyrightYear) {
        this.copyrightYear = copyrightYear;
    }

    public String getProfile() {
        return profile;
    }

    public void setProfile(String profile) {
        this.profile = profile;
    }

    public boolean isAddressEnabled() {
        return addressEnabled;
    }

    public void setAddressEnabled(boolean addressEnabled) {
        this.addressEnabled = addressEnabled;
    }

    public String getCaptchaType() {
        return captchaType;
    }

    public void setCaptchaType(String captchaType) {
        this.captchaType = captchaType;
    }

    public String getAesKey() {
        return aesKey;
    }

    public void setAesKey(String aesKey) {
        this.aesKey = aesKey;
    }

    /**
     * 在 profile 下解析子目录；未配置 profile 时落到系统临时目录，避免拼出 {@code null/xxx}
     */
    public String resolveUnderProfile(String child) {
        if (StringUtils.isNotEmpty(profile)) {
            return Paths.get(profile, child).toString();
        }
        return Paths.get(System.getProperty("java.io.tmpdir"), "winter", child).toString();
    }

    /**
     * 导入上传路径
     */
    public String getImportPath() {
        return resolveUnderProfile("import");
    }

    /**
     * 头像上传路径
     */
    public String getAvatarPath() {
        return resolveUnderProfile("avatar");
    }

    /**
     * 下载路径
     */
    public String getDownloadPath() {
        return resolveUnderProfile("download") + "/";
    }

    /**
     * 上传路径
     */
    public String getUploadPath() {
        return resolveUnderProfile("upload");
    }

    /**
     * Redis 等缓存 key：{@code name:cacheKey}
     */
    public String joinKey(String cacheKey) {
        return name + Constants.COLON + cacheKey;
    }
}
