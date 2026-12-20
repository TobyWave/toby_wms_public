package com.example.wms.aspect;

import org.lionsoul.ip2region.xdb.Searcher;
import org.lionsoul.ip2region.xdb.Version;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.nio.file.Path;
import java.util.*;

@Component
class IpLocationService {
    private final Map<IpAddressMatcher, String> sites = new LinkedHashMap<>();
    private final Path directory;
    private List<IpAddressMatcher> proxies = List.of();

    @Value("${audit.trusted-proxies:}")
    void setProxies(String ranges) {
        proxies = Arrays.stream(ranges.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .map(IpAddressMatcher::new).toList();
    }

    String clientIp(jakarta.servlet.http.HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        String chain = request.getHeader("X-Forwarded-For");
        if (chain == null || chain.isBlank()) chain = request.getHeader("X-Real-IP");
        if (chain == null || proxies.isEmpty()) return ip;
        String[] hops = chain.split(",");
        for (int i = hops.length - 1; i >= 0; i--) {
            String peer = ip;
            if (peer == null || proxies.stream().noneMatch(proxy -> proxy.matches(peer))) break;
            String candidate = hops[i].trim();
            if (!candidate.matches("[0-9a-fA-F:.]{2,45}") || !(candidate.contains(":")
                    || candidate.matches("[0-9]+[.][0-9]+[.][0-9]+[.][0-9]+"))) break;
            try {
                ip = InetAddress.getByName(candidate).getHostAddress();
            } catch (java.net.UnknownHostException ignored) {
                break;
            }
        }
        return ip;
    }


    IpLocationService(@Value("${audit.ip-directory:config}") String directory,
                      @Value("${audit.sites:}") String mappings) {
        this.directory = Path.of(directory);
        for (String item : mappings.split(",")) {
            String[] pair = item.split("=", 2);
            if (pair.length == 2) sites.put(new IpAddressMatcher(pair[0].trim()), pair[1].trim());
        }
    }

    String resolve(String input) {
        if (input == null || !input.trim().matches("[0-9a-fA-F:.]{2,45}")
                || !(input.contains(":") || input.matches("[0-9]+[.][0-9]+[.][0-9]+[.][0-9]+"))) return "地址无效";
        try {
            InetAddress address = InetAddress.getByName(input.trim());
            if (address.isLoopbackAddress()) return "本机";
            for (var entry : sites.entrySet()) {
                if (entry.getKey().matches(address.getHostAddress())) return entry.getValue();
            }
            byte[] bytes = address.getAddress();
            boolean v4 = bytes.length == 4;
            if (address.isSiteLocalAddress() || address.isLinkLocalAddress()
                    || (!v4 && (bytes[0] & 254) == 252)) return "内网";
            var file = directory.resolve(v4 ? "ip2region_v4.xdb" : "ip2region_v6.xdb").toFile();
            if (!file.isFile()) return "公网（无地址库）";
            Searcher searcher = Searcher.newWithFileOnly(v4 ? Version.IPv4 : Version.IPv6, file);
            try {
                String region = searcher.search(bytes);
                if (region == null) return "公网（未收录）";
                String name = Arrays.stream(region.split("[|]")).filter(s -> !s.isBlank() && !s.equals("0"))
                        .distinct().collect(java.util.stream.Collectors.joining(" / "));
                return name.isBlank() ? "公网（未收录）" : name;
            } finally {
                searcher.close();
            }
        } catch (java.net.UnknownHostException ignored) {
            return "地址无效";
        } catch (Exception ignored) {
            return "地址解析失败";
        }
    }
}
