package com.taskflowpro.auth.application.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class MfaTotpService {

    private static final String HMAC_ALGO = "HmacSHA1";
    private static final int TOTP_DIGITS = 6;
    private static final int TOTP_STEP_SECONDS = 30;
    private static final int TOTP_WINDOW = 1;
    private static final int SECRET_BYTES = 20;
    private static final int BACKUP_CODE_COUNT = 8;
    private static final int BACKUP_CODE_DIGITS = 8;
    private static final String BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        secureRandom.nextBytes(bytes);
        return encodeBase32(bytes);
    }

    public String getQrCodeUri(String email, String secret, String issuer) {
        String encodedIssuer = URLEncoder.encode(issuer, StandardCharsets.UTF_8).replace("+", "%20");
        String encodedEmail = URLEncoder.encode(email, StandardCharsets.UTF_8).replace("+", "%20");
        return "otpauth://totp/" + encodedIssuer + ":" + encodedEmail
            + "?secret=" + secret
            + "&issuer=" + encodedIssuer
            + "&algorithm=SHA1&digits=" + TOTP_DIGITS + "&period=" + TOTP_STEP_SECONDS;
    }

    public boolean verify(String secret, int code) {
        long currentStep = Instant.now().getEpochSecond() / TOTP_STEP_SECONDS;
        for (int delta = -TOTP_WINDOW; delta <= TOTP_WINDOW; delta++) {
            if (generateTotp(secret, currentStep + delta) == code) {
                return true;
            }
        }
        return false;
    }

    public List<String> generateBackupCodes() {
        List<String> codes = new ArrayList<>(BACKUP_CODE_COUNT);
        for (int i = 0; i < BACKUP_CODE_COUNT; i++) {
            long value = Math.abs(secureRandom.nextLong()) % pow10(BACKUP_CODE_DIGITS);
            codes.add(String.format("%0" + BACKUP_CODE_DIGITS + "d", value));
        }
        return codes;
    }

    public String encodeBackupCodes(List<String> codes) {
        return String.join(",", codes);
    }

    public List<String> decodeBackupCodes(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(List.of(encoded.split(",")));
    }

    private int generateTotp(String base32Secret, long timeStep) {
        try {
            byte[] key = decodeBase32(base32Secret);
            byte[] msg = ByteBuffer.allocate(Long.BYTES).putLong(timeStep).array();
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(key, HMAC_ALGO));
            byte[] hash = mac.doFinal(msg);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                | ((hash[offset + 1] & 0xFF) << 16)
                | ((hash[offset + 2] & 0xFF) << 8)
                | (hash[offset + 3] & 0xFF);
            return binary % (int) pow10(TOTP_DIGITS);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Falha ao gerar TOTP", e);
        }
    }

    private static long pow10(int exp) {
        long result = 1;
        for (int i = 0; i < exp; i++) {
            result *= 10;
        }
        return result;
    }

    private String encodeBase32(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                bitsLeft -= 5;
                sb.append(BASE32_CHARS.charAt((buffer >> bitsLeft) & 0x1F));
            }
        }
        if (bitsLeft > 0) {
            sb.append(BASE32_CHARS.charAt((buffer << (5 - bitsLeft)) & 0x1F));
        }
        return sb.toString();
    }

    private byte[] decodeBase32(String base32) {
        String upper = base32.toUpperCase().replaceAll("[^A-Z2-7]", "");
        int outputLength = upper.length() * 5 / 8;
        byte[] result = new byte[outputLength];
        int buffer = 0;
        int bitsLeft = 0;
        int idx = 0;
        for (char c : upper.toCharArray()) {
            buffer = (buffer << 5) | BASE32_CHARS.indexOf(c);
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bitsLeft -= 8;
                result[idx++] = (byte) (buffer >> bitsLeft);
            }
        }
        return result;
    }
}
