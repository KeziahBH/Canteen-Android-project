package com.example.canteen.utilities;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class EncryptUtil {
    public static String encrypt(String inStr) {
        String out = "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(inStr.getBytes(StandardCharsets.UTF_8));
            out = byte2hex(digest);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return out;
    }

    public static String byte2hex(byte[] b) {
        StringBuffer hs = new StringBuffer();
        for (int n = 0; n < b.length; n++) {
            String stmp = Integer.toHexString(b[n] & 0xFF);
            if (stmp.length() == 1) {
                hs.append("0").append(stmp);
            } else {
                hs.append(stmp);
            }
        }
        return hs.toString().toUpperCase();
    }
}
