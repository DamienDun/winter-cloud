package com.winter.cloud.common.core.utils.ip;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.winter.cloud.common.core.config.WinterConfig;
import com.winter.cloud.common.core.constant.Constants;
import com.winter.cloud.common.core.utils.SpringUtils;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.utils.http.HttpUtils;

/**
 * 获取地址类
 * 
 * @author winter
 */
public class AddressUtils
{
    private static final Logger log = LoggerFactory.getLogger(AddressUtils.class);

    // IP地址查询
    public static final String IP_URL = "http://whois.pconline.com.cn/ipJson.jsp";

    // 未知地址
    public static final String UNKNOWN = "XX XX";

    public static String getRealAddressByIP(String ip)
    {
        // 内网不查询
        if (IpUtils.internalIp(ip))
        {
            return "内网IP";
        }
        boolean addressEnabled = false;
        try {
            addressEnabled = SpringUtils.getBean(WinterConfig.class).isAddressEnabled();
        } catch (Exception ignored) {
            // Spring 未就绪时不做外网归属查询
        }
        if (addressEnabled)
        {
            try
            {
                String rspStr = HttpUtils.sendGet(IP_URL, "ip=" + ip + "&json=true", Constants.GBK);
                if (StringUtils.isEmpty(rspStr))
                {
                    log.error("获取地理位置异常 {}", ip);
                    return UNKNOWN;
                }
                JSONObject obj = JSON.parseObject(rspStr);
                String region = obj.getString("pro");
                String city = obj.getString("city");
                return String.format("%s %s", region, city);
            }
            catch (Exception e)
            {
                log.error("获取地理位置异常 {}", ip);
            }
        }
        return UNKNOWN;
    }
}
