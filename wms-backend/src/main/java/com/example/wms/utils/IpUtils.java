package com.example.wms.utils;

import jakarta.servlet.http.HttpServletRequest;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * IP地址工具类
 *
 * 提供获取IP地址和根据IP获取地址的功能
 *
 * @author WMS System
 * @since 2026-01-29
 */
public class IpUtils {

    /**
     * 未知IP
     */
    private static final String UNKNOWN = "unknown";

    /**
     * 本地IP地址
     */
    private static final String LOCALHOST_IP = "127.0.0.1";

    /**
     * 本地IP地址（IPv6）
     */
    private static final String LOCALHOST_IP_16 = "0:0:0:0:0:0:0:1";

    /**
     * 获取客户端IP地址
     *
     * @param request 请求对象
     * @return IP地址
     */
    public static String getIpAddr(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN;
        }

        String ip = request.getHeader("x-forwarded-for");
        if (ip == null || ip.isEmpty() || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Forwarded-For");
        }
        if (ip == null || ip.isEmpty() || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        // 对于通过多个代理的情况，第一个IP为客户端真实IP,多个IP按照','分割
        if (ip != null && ip.length() > 0) {
            int index = ip.indexOf(',');
            if (index > 0) {
                ip = ip.substring(0, index);
            }
        }

        // 转换IPv6为IPv4
        if (LOCALHOST_IP_16.equals(ip)) {
            ip = LOCALHOST_IP;
        }

        return ip;
    }

    /**
     * 根据IP地址获取真实地址
     *
     * 这里只是返回一个占位符，实际应用中可以调用第三方IP地址查询API
     * 例如：淘宝IP地址查询API、百度IP地址查询API等
     *
     * @param ip IP地址
     * @return 真实地址
     */
    public static String getRealAddressByIP(String ip) {
        if (ip == null || ip.isEmpty()) {
            return "";
        }

        // 本地地址
        if (LOCALHOST_IP.equals(ip) || LOCALHOST_IP_16.equals(ip)) {
            return "本地";
        }

        // 内网地址
        if (isInternalIp(ip)) {
            return "内网";
        }

        // TODO: 实际应用中可以调用第三方IP地址查询API
        // 这里返回一个占位符
        return "未知位置";

        /*
        // 示例：调用淘宝IP地址查询API
        try {
            String url = "http://ip.taobao.com/outGetIpInfo?ip=" + ip + "&accessKey=alibaba-inc";
            String response = HttpUtil.get(url);
            // 解析JSON获取地址信息
            // ...
        } catch (Exception e) {
            log.error("获取IP地址失败", e);
        }
        return "未知";
        */
    }

    /**
     * 判断是否内网IP
     *
     * @param ip IP地址
     * @return 是否内网IP
     */
    public static boolean isInternalIp(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }

        // 本地地址
        if (LOCALHOST_IP.equals(ip) || LOCALHOST_IP_16.equals(ip)) {
            return true;
        }

        // A类地址: 10.0.0.0 - 10.255.255.255
        if (ip.startsWith("10.")) {
            return true;
        }

        // B类地址: 172.16.0.0 - 172.31.255.255
        if (ip.startsWith("172.")) {
            String[] parts = ip.split("\\.");
            if (parts.length >= 2) {
                int second = Integer.parseInt(parts[1]);
                if (second >= 16 && second <= 31) {
                    return true;
                }
            }
        }

        // C类地址: 192.168.0.0 - 192.168.255.255
        if (ip.startsWith("192.168.")) {
            return true;
        }

        return false;
    }

    /**
     * 获取主机名
     *
     * @return 主机名
     */
    public static String getHostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "未知";
        }
    }

    /**
     * 获取主机IP地址
     *
     * @return 主机IP地址
     */
    public static String getHostIp() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            return LOCALHOST_IP;
        }
    }
}
