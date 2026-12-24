package voice;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Checks the X-Twilio-Signature header so only Twilio can drive a call. */
public final class TwilioSignature {
    private TwilioSignature() {}

    public static String compute(String authToken, String url, Map<String, String> params) throws Exception {
        StringBuilder data = new StringBuilder(url);
        for (Map.Entry<String, String> e : new TreeMap<>(params).entrySet()) data.append(e.getKey()).append(e.getValue());
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(authToken.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
        return Base64.getEncoder().encodeToString(mac.doFinal(data.toString().getBytes(StandardCharsets.UTF_8)));
    }

    public static boolean valid(String authToken, String url, Map<String, String> params, String header) {
        if (header == null) return false;
        try {
            return MessageDigest.isEqual(compute(authToken, url, params).getBytes(StandardCharsets.UTF_8),
                                         header.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }
}
