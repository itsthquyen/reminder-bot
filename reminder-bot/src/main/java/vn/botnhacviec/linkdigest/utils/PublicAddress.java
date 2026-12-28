package vn.botnhacviec.linkdigest.utils;

import java.net.Inet4Address;
import java.net.InetAddress;

/** Phân biệt địa chỉ ngoài Internet với địa chỉ nội bộ, để link không dẫn bot vào mạng của máy chủ. */
public final class PublicAddress {

    private PublicAddress() {
    }

    public static boolean isPublic(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                || address.isMulticastAddress()) return false;
        byte[] b = address.getAddress();
        return address instanceof Inet4Address ? publicV4(b[0] & 0xFF, b[1] & 0xFF, b[2] & 0xFF) : publicV6(b);
    }

    private static boolean publicV4(int a, int b, int c) {
        if (a == 0 || a == 10 || a == 127 || a >= 224) return false;
        if (a == 100 && b >= 64 && b < 128) return false;                       // mạng của nhà mạng
        if (a == 169 && b == 254 || a == 172 && b >= 16 && b < 32) return false;
        if (a == 192 && (b == 168 || b == 0 && (c == 0 || c == 2))) return false;
        if (a == 198 && (b == 18 || b == 19 || b == 51 && c == 100)) return false;
        return !(a == 203 && b == 0 && c == 113);
    }

    private static boolean publicV6(byte[] b) {
        int first = b[0] & 0xFF;
        int second = b[1] & 0xFF;
        if ((first & 0xFE) == 0xFC) return false;                               // fc00::/7
        if (first == 0x20 && second == 0x02) return false;                      // 6to4, có thể gói địa chỉ nội bộ
        if (first == 0x20 && second == 0x01 && (b[2] == 0 && b[3] == 0 || (b[2] & 0xFF) == 0x0D && (b[3] & 0xFF) == 0xB8)) return false;
        if (first == 0 && second == 0x64) return false;                         // 64:ff9b::, gói IPv4
        return first >= 0x20 && first <= 0x3F;                                  // chỉ 2000::/3 là địa chỉ toàn cầu
    }
}
