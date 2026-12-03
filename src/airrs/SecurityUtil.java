package airrs;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public final class SecurityUtil {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String SESSION_SECRET = resolveSecret();

    private SecurityUtil() {
    }

    private static String resolveSecret() {
        String env = System.getenv("SESSION_SECRET");
        if (env != null && !env.isBlank()) {
            return env;
        }
        return randomHex(32);
    }

    public static String sha256Hex(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            return toHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public static String hashTrackingCode(String code) {
        return sha256Hex((code == null ? "" : code).trim().toUpperCase());
    }

    public static String hashPassword(String password) {
        String saltHex = randomHex(16);
        byte[] derived = pbkdf2(password, saltHex);
        return "pbkdf2$" + saltHex + ":" + toHex(derived);
    }

    public static boolean verifyPassword(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }
        if (!storedHash.startsWith("pbkdf2$")) {
            return false;
        }
        String body = storedHash.substring("pbkdf2$".length());
        int idx = body.indexOf(':');
        if (idx <= 0 || idx >= body.length() - 1) {
            return false;
        }
        String saltHex = body.substring(0, idx);
        String keyHex = body.substring(idx + 1);
        byte[] expected = fromHex(keyHex);
        if (expected == null) {
            return false;
        }
        byte[] actual = pbkdf2(password, saltHex);
        return MessageDigest.isEqual(actual, expected);
    }

    public static String signToken(String username, UserRole role) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("username", username);
        payload.put("role", role.name());
        payload.put("exp", System.currentTimeMillis() + 8L * 60L * 60L * 1000L);

        String encoded = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(JsonUtil.stringify(payload).getBytes(StandardCharsets.UTF_8));
        String signature = hmacSha256Base64Url(encoded);
        return encoded + "." + signature;
    }

    public static TokenPayload verifyToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 2) {
            return null;
        }
        String encoded = parts[0];
        String sig = parts[1];
        String expectedSig = hmacSha256Base64Url(encoded);
        if (!MessageDigest.isEqual(
            sig.getBytes(StandardCharsets.UTF_8),
            expectedSig.getBytes(StandardCharsets.UTF_8)
        )) {
            return null;
        }
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(encoded);
            String json = new String(decoded, StandardCharsets.UTF_8);
            Map<String, Object> map = JsonUtil.parseObject(json);
            String username = JsonUtil.asString(map.get("username"));
            String roleStr = JsonUtil.asString(map.get("role"));
            long exp = JsonUtil.asLong(map.get("exp"), 0L);
            if (username == null || username.isBlank() || System.currentTimeMillis() > exp) {
                return null;
            }
            UserRole role = UserRole.valueOf(roleStr);
            return new TokenPayload(username, role, exp);
        } catch (Exception e) {
            return null;
        }
    }

    public static int randomInt(int minInclusive, int maxExclusive) {
        return minInclusive + RANDOM.nextInt(maxExclusive - minInclusive);
    }

    public static String randomHex(int byteCount) {
        byte[] bytes = new byte[byteCount];
        RANDOM.nextBytes(bytes);
        return toHex(bytes);
    }

    private static byte[] pbkdf2(String password, String saltHex) {
        try {
            PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                saltHex.getBytes(StandardCharsets.UTF_8),
                12000,
                256
            );
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("PBKDF2 unavailable", e);
        }
    }

    private static String hmacSha256Base64Url(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec key = new SecretKeySpec(SESSION_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(key);
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 unavailable", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    private static byte[] fromHex(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            return null;
        }
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(hex.charAt(i * 2), 16);
            int lo = Character.digit(hex.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) return null;
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }

    public static final class TokenPayload {
        public final String username;
        public final UserRole role;
        public final long exp;

        public TokenPayload(String username, UserRole role, long exp) {
            this.username = username;
            this.role = role;
            this.exp = exp;
        }
    }
}
