package com.aiproject.init.service.common;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.URI;
import java.util.Collections;

/**
 * 对外访问地址：配置里写 localhost 时，自动换成这台机器的局域网 IPv4。
 *
 * <p>后台菜单生成的预约二维码要发给来宾用手机扫，localhost 在手机上打不开，
 * 所以这里在启动时把主机名解析成本机内网地址（保留原端口与协议）。
 */
public final class PublicAddress {

    private static volatile String cached;

    private PublicAddress() {
    }

    public static String resolve(String configured) {
        String hit = cached;
        if (hit != null) {
            return hit;
        }
        String base = configured == null ? "" : configured.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        try {
            URI uri = URI.create(base);
            String host = uri.getHost();
            if (host != null && isLoopback(host)) {
                String ip = lanIpv4();
                if (ip != null) {
                    base = new URI(uri.getScheme(), null, ip, uri.getPort(), uri.getPath(), null, null).toString();
                }
            }
        } catch (Exception ignored) {
            // 配置不是合法 URL 时原样返回，交给页面暴露问题
        }
        cached = base;
        return base;
    }

    private static boolean isLoopback(String host) {
        return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "0.0.0.0".equals(host);
    }

    /** 取本机内网 IPv4：跳过虚拟机网卡，优先真实无线/有线网卡。 */
    public static String lanIpv4() {
        String best = null;
        int bestScore = Integer.MIN_VALUE;
        try {
            for (NetworkInterface nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nic.isUp() || nic.isLoopback()) {
                    continue;
                }
                String name = ((nic.getDisplayName() == null ? "" : nic.getDisplayName()) + " "
                        + (nic.getName() == null ? "" : nic.getName())).toLowerCase();
                if (name.contains("vmware") || name.contains("virtual") || name.contains("hyper-v")
                        || name.contains("vethernet") || name.contains("wsl") || name.contains("docker")
                        || name.contains("vpn") || name.contains("loopback") || name.contains("tap")
                        || name.contains("tun")) {
                    continue;
                }
                int score = 0;
                if (name.contains("wlan") || name.contains("wi-fi") || name.contains("wifi")
                        || name.contains("wireless") || name.contains("以太网") || name.contains("ethernet")) {
                    score += 10;
                }
                for (InetAddress addr : Collections.list(nic.getInetAddresses())) {
                    if (!(addr instanceof Inet4Address) || addr.isLoopbackAddress() || addr.isLinkLocalAddress()) {
                        continue;
                    }
                    String ip = addr.getHostAddress();
                    int total = score + privateScore(ip);
                    if (total > bestScore) {
                        bestScore = total;
                        best = ip;
                    }
                }
            }
        } catch (Exception ignored) {
            return null;
        }
        return best;
    }

    private static int privateScore(String ip) {
        if (ip.startsWith("192.168.")) {
            return 3;
        }
        if (ip.startsWith("10.")) {
            return 2;
        }
        if (isPrivate172(ip)) {
            return 1;
        }
        return 0;
    }

    private static boolean isPrivate172(String ip) {
        if (!ip.startsWith("172.")) {
            return false;
        }
        String[] parts = ip.split("\\.");
        if (parts.length < 2) {
            return false;
        }
        try {
            int second = Integer.parseInt(parts[1]);
            return second >= 16 && second <= 31;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
