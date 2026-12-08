package com.winter.cloud.common.export.store;

import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 通过访问 URL 拉取对象存储中的导出文件（任意节点可用）。
 */
public final class HttpUrlExportSupport {

    private HttpUrlExportSupport() {
    }

    public static void copyUrlTo(String fileUrl, OutputStream out) {
        if (StringUtils.isEmpty(fileUrl) || out == null) {
            throw new ServiceException("导出文件地址无效");
        }
        HttpURLConnection conn = null;
        try {
            URL url = new URL(fileUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15_000);
            conn.setReadTimeout(120_000);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new ServiceException("拉取导出文件失败, HTTP " + code);
            }
            try (InputStream in = conn.getInputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) >= 0) {
                    out.write(buf, 0, n);
                }
                out.flush();
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("拉取导出文件失败: " + e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public static boolean looksLikeUrl(String value) {
        if (StringUtils.isEmpty(value)) {
            return false;
        }
        String v = value.trim().toLowerCase();
        return v.startsWith("http://") || v.startsWith("https://");
    }
}
