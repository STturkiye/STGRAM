package ni.shikatu.re_extera.utils;

import android.util.Base64;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Parola korumali AES-256-GCM (.stgram) yedek sifreleme yardimcisi.
 * PBKDF2WithHmacSHA256 (100.000 iterasyon, 16B salt, 12B IV, 128-bit GCM auth tag).
 */
public final class BackupCryptoHelper {
    public static final String HEADER_PREFIX = "STGRAM_ENC_V1:";

    private static final int PBKDF2_ITERATIONS = 100_000;
    private static final int KEY_BITS = 256;
    private static final int KEY_BYTES = 32;
    private static final int SALT_BYTES = 16;
    private static final int IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final int GCM_TAG_BYTES = 16;
    private static final int MAX_ENCRYPTED_BYTES = 8 * 1024 * 1024;

    private BackupCryptoHelper() {}

    public static boolean isEncrypted(String payload) {
        if (payload == null) {
            return false;
        }
        return normalizePayload(payload).startsWith(HEADER_PREFIX);
    }

    public static String encrypt(String plaintext, char[] password) throws Exception {
        if (plaintext == null) {
            throw new IllegalArgumentException("Yedek icerigi bos olamaz.");
        }
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Yedek sifresi bos olamaz.");
        }

        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_BYTES];
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(salt);
        random.nextBytes(iv);

        byte[] keyBytes = deriveKey256(password, salt);
        try {
            SecretKeySpec keySpec = new SecretKeySpec(keyBytes, "AES");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] cipherBytes = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            byte[] packed = new byte[SALT_BYTES + IV_BYTES + cipherBytes.length];
            System.arraycopy(salt, 0, packed, 0, SALT_BYTES);
            System.arraycopy(iv, 0, packed, SALT_BYTES, IV_BYTES);
            System.arraycopy(cipherBytes, 0, packed, SALT_BYTES + IV_BYTES, cipherBytes.length);

            return HEADER_PREFIX + Base64.encodeToString(packed, Base64.NO_WRAP);
        } finally {
            Arrays.fill(keyBytes, (byte) 0);
        }
    }

    public static String decrypt(String encryptedPayload, char[] password) throws Exception {
        if (!isEncrypted(encryptedPayload)) {
            throw new IllegalArgumentException("Gecersiz sifreli yedek basligi.");
        }
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Yedek sifresi bos olamaz.");
        }

        String trimmed = normalizePayload(encryptedPayload);
        String b64Body = trimmed.substring(HEADER_PREFIX.length()).trim();
        if (b64Body.isEmpty()) {
            throw new IllegalArgumentException("Sifreli yedek verisi bos.");
        }

        byte[] packed = Base64.decode(b64Body, Base64.DEFAULT);
        if (packed == null || packed.length < SALT_BYTES + IV_BYTES + GCM_TAG_BYTES) {
            throw new IllegalArgumentException("Sifreli yedek verisi bozuk veya eksik.");
        }
        if (packed.length > MAX_ENCRYPTED_BYTES) {
            throw new IllegalArgumentException("Sifreli yedek dosyasi izin verilen boyut sinirini asiyor.");
        }

        byte[] salt = Arrays.copyOfRange(packed, 0, SALT_BYTES);
        byte[] iv = Arrays.copyOfRange(packed, SALT_BYTES, SALT_BYTES + IV_BYTES);
        byte[] cipherBytes = Arrays.copyOfRange(packed, SALT_BYTES + IV_BYTES, packed.length);

        byte[] keyBytes = deriveKey256(password, salt);
        try {
            SecretKeySpec keySpec = new SecretKeySpec(keyBytes, "AES");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plainBytes = cipher.doFinal(cipherBytes);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } finally {
            Arrays.fill(keyBytes, (byte) 0);
        }
    }

    private static String normalizePayload(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        if (!t.isEmpty() && t.charAt(0) == '\uFEFF') {
            t = t.substring(1).trim();
        }
        return t;
    }

    private static byte[] deriveKey256(char[] password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_BITS);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException fallbackForLegacyApi) {
            return pbkdf2HmacSha256Fallback(password, salt, PBKDF2_ITERATIONS, KEY_BYTES);
        } finally {
            spec.clearPassword();
        }
    }

    private static byte[] pbkdf2HmacSha256Fallback(char[] password, byte[] salt, int iterations, int dkLen) throws Exception {
        ByteBuffer utf8Buf = StandardCharsets.UTF_8.encode(CharBuffer.wrap(password));
        byte[] pwdBytes = new byte[utf8Buf.remaining()];
        utf8Buf.get(pwdBytes);
        if (utf8Buf.hasArray()) {
            Arrays.fill(utf8Buf.array(), (byte) 0);
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(pwdBytes, "HmacSHA256"));
            int hLen = mac.getMacLength();
            int blocks = (dkLen + hLen - 1) / hLen;
            byte[] out = new byte[dkLen];
            byte[] intBlock = new byte[4];
            for (int block = 1; block <= blocks; block++) {
                intBlock[0] = (byte) (block >>> 24);
                intBlock[1] = (byte) (block >>> 16);
                intBlock[2] = (byte) (block >>> 8);
                intBlock[3] = (byte) block;

                mac.update(salt);
                byte[] u = mac.doFinal(intBlock);
                byte[] t = Arrays.copyOf(u, u.length);
                for (int iter = 1; iter < iterations; iter++) {
                    u = mac.doFinal(u);
                    for (int k = 0; k < t.length; k++) {
                        t[k] ^= u[k];
                    }
                }
                int offset = (block - 1) * hLen;
                int copyLen = Math.min(hLen, dkLen - offset);
                System.arraycopy(t, 0, out, offset, copyLen);
            }
            return out;
        } finally {
            Arrays.fill(pwdBytes, (byte) 0);
        }
    }
}
