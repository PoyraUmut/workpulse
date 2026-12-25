package com.workpulse.auth.service.impl;

import com.workpulse.auth.dto.response.MfaSetupResponse;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.service.MfaService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.sql.Timestamp;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MfaServiceImpl implements MfaService {

    private static final String ISSUER = "WorkPulse";
    private static final int SECRET_LENGTH = 20;
    private static final int TOTP_WINDOW = 1;
    private static final char[] RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int RECOVERY_CODE_COUNT = 10;
    private static final int RECOVERY_CODE_LENGTH = 12;

    private final UserRepository userRepository;
    private final TenantService tenantService;
    private final JdbcTemplate jdbcTemplate;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.auth.mfa-encryption-key:}")
    private String encryptionKey;

    @Override
    @Transactional
    public MfaSetupResponse beginSetup() {
        User user = currentUser();
        if (Boolean.TRUE.equals(user.getMfaEnabled())) {
            throw new BusinessException("Multi-factor authentication is already enabled.");
        }

        byte[] secretBytes = new byte[SECRET_LENGTH];
        secureRandom.nextBytes(secretBytes);
        String secret = base32Encode(secretBytes);
        user.setMfaPendingSecretEncrypted(encrypt(secret));
        userRepository.save(user);

        String label = ISSUER + ":" + user.getEmail();
        String uri = "otpauth://totp/" + encode(label)
                + "?secret=" + secret
                + "&issuer=" + encode(ISSUER)
                + "&algorithm=SHA1&digits=6&period=30";

        return new MfaSetupResponse(secret, uri);
    }

    @Override
    @Transactional
    public void confirmSetup(String code) {
        User user = currentUser();
        String pendingSecret = decrypt(user.getMfaPendingSecretEncrypted());
        if (pendingSecret == null || !verifyTotp(pendingSecret, code)) {
            throw new BusinessException("Authenticator code is invalid or setup has expired.");
        }

        user.setMfaSecretEncrypted(user.getMfaPendingSecretEncrypted());
        user.setMfaPendingSecretEncrypted(null);
        user.setMfaEnabled(true);
        user.setTokenVersion(Math.addExact(user.getTokenVersion(), 1));
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void disable(String code) {
        User user = currentUser();
        if (!Boolean.TRUE.equals(user.getMfaEnabled())
                || !verifyTotp(decrypt(user.getMfaSecretEncrypted()), code)) {
            throw new BusinessException("Authenticator code is invalid.");
        }

        if (isMfaRequired(user)) {
            throw new BusinessException("Multi-factor authentication cannot be disabled for this account.");
        }

        jdbcTemplate.update("DELETE FROM mfa_recovery_codes WHERE user_id = ?", user.getId());
        user.setMfaEnabled(false);
        user.setMfaSecretEncrypted(null);
        user.setMfaPendingSecretEncrypted(null);
        user.setTokenVersion(Math.addExact(user.getTokenVersion(), 1));
        userRepository.save(user);
    }

    @Override
    @Transactional
    public List<String> regenerateRecoveryCodes(String code) {
        User user = currentUser();
        if (!Boolean.TRUE.equals(user.getMfaEnabled())
                || !verifyTotp(decrypt(user.getMfaSecretEncrypted()), code)) {
            throw new BusinessException("Authenticator code is invalid.");
        }

        jdbcTemplate.update("DELETE FROM mfa_recovery_codes WHERE user_id = ?", user.getId());
        List<String> recoveryCodes = new ArrayList<>();
        for (int i = 0; i < RECOVERY_CODE_COUNT; i++) {
            String recoveryCode = generateRecoveryCode();
            jdbcTemplate.update(
                    "INSERT INTO mfa_recovery_codes (id, user_id, code_hash, created_at) VALUES (?, ?, ?, CURRENT_TIMESTAMP)",
                    UUID.randomUUID(),
                    user.getId(),
                    hashRecoveryCode(recoveryCode)
            );
            recoveryCodes.add(recoveryCode);
        }
        return recoveryCodes;
    }

    @Override
    @Transactional
    public boolean consumeRecoveryCode(UUID userId, String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        int updated = jdbcTemplate.update(
                "UPDATE mfa_recovery_codes SET used_at = CURRENT_TIMESTAMP WHERE user_id = ? AND code_hash = ? AND used_at IS NULL",
                userId,
                hashRecoveryCode(code)
        );
        return updated == 1;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean verifyLoginCode(UUID userId, String code) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Authenticator or recovery code is invalid."));
        if (!Boolean.TRUE.equals(user.getMfaEnabled())) {
            return false;
        }

        jdbcTemplate.update(
                "INSERT INTO mfa_login_attempts (user_id, failed_attempts, updated_at) VALUES (?, 0, CURRENT_TIMESTAMP) ON CONFLICT (user_id) DO NOTHING",
                userId
        );
        Timestamp lockedUntil = jdbcTemplate.queryForObject(
                "SELECT locked_until FROM mfa_login_attempts WHERE user_id = ? FOR UPDATE",
                Timestamp.class,
                userId
        );
        if (lockedUntil != null && lockedUntil.after(new Timestamp(System.currentTimeMillis()))) {
            return false;
        }
        if (lockedUntil != null) {
            jdbcTemplate.update(
                    "UPDATE mfa_login_attempts SET failed_attempts = 0, locked_until = NULL, updated_at = CURRENT_TIMESTAMP WHERE user_id = ?",
                    userId
            );
        }

        boolean valid = code != null && code.matches("\\d{6}")
                ? verifyTotp(decrypt(user.getMfaSecretEncrypted()), code)
                : consumeRecoveryCode(userId, code);

        if (valid) {
            jdbcTemplate.update("DELETE FROM mfa_login_attempts WHERE user_id = ?", userId);
            return true;
        }

        jdbcTemplate.update(
                "UPDATE mfa_login_attempts SET failed_attempts = failed_attempts + 1, locked_until = CASE WHEN failed_attempts + 1 >= 5 THEN CURRENT_TIMESTAMP + INTERVAL '15 minutes' ELSE NULL END, updated_at = CURRENT_TIMESTAMP WHERE user_id = ?",
                userId
        );
        return false;
    }

    private User currentUser() {
        return userRepository.findByIdAndOrganization_Id(
                        tenantService.getUserId(),
                        tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    private boolean isMfaRequired(User user) {
        return Boolean.TRUE.equals(user.getOrganizationOwner())
                || user.getRole().name().equals("ADMIN");
    }

    private String generateRecoveryCode() {
        StringBuilder code = new StringBuilder(RECOVERY_CODE_LENGTH + 2);
        for (int i = 0; i < RECOVERY_CODE_LENGTH; i++) {
            if (i == 4 || i == 8) {
                code.append('-');
            }
            code.append(RECOVERY_ALPHABET[secureRandom.nextInt(RECOVERY_ALPHABET.length)]);
        }
        return code.toString();
    }

    private String hashRecoveryCode(String code) {
        try {
            String normalized = code.replace("-", "").replace(" ", "").toUpperCase();
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(normalized.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to protect recovery code.", ex);
        }
    }

    private boolean verifyTotp(String secret, String code) {
        if (secret == null || code == null || !code.matches("\\d{6}")) {
            return false;
        }

        long currentStep = System.currentTimeMillis() / 30_000L;
        for (long offset = -TOTP_WINDOW; offset <= TOTP_WINDOW; offset++) {
            if (generateTotp(secret, currentStep + offset).equals(code)) {
                return true;
            }
        }
        return false;
    }

    private String generateTotp(String secret, long counter) {
        try {
            byte[] key = base32Decode(secret);
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(counter).array());
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            return String.format("%06d", binary % 1_000_000);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to verify authenticator code.", ex);
        }
    }

    private String encrypt(String value) {
        try {
            byte[] nonce = new byte[12];
            secureRandom.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey(), new GCMParameterSpec(128, nonce));
            byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(nonce.length + encrypted.length)
                    .put(nonce).put(encrypted).array());
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to protect MFA secret.", ex);
        }
    }

    private String decrypt(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            byte[] payload = Base64.getDecoder().decode(value);
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            byte[] nonce = new byte[12];
            buffer.get(nonce);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey(), new GCMParameterSpec(128, nonce));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to read protected MFA secret.", ex);
        }
    }

    private SecretKeySpec encryptionKey() {
        if (encryptionKey == null || encryptionKey.isBlank()) {
            throw new IllegalStateException("app.auth.mfa-encryption-key must be configured.");
        }
        byte[] key = Base64.getDecoder().decode(encryptionKey);
        if (key.length != 32) {
            throw new IllegalStateException("MFA encryption key must be a base64-encoded 32-byte value.");
        }
        return new SecretKeySpec(key, "AES");
    }

    private String base32Encode(byte[] input) {
        final char[] alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray();
        StringBuilder result = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte value : input) {
            buffer = (buffer << 8) | (value & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                result.append(alphabet[(buffer >> (bitsLeft - 5)) & 31]);
                bitsLeft -= 5;
            }
        }
        if (bitsLeft > 0) {
            result.append(alphabet[(buffer << (5 - bitsLeft)) & 31]);
        }
        return result.toString();
    }

    private byte[] base32Decode(String value) {
        String normalized = value.replace("=", "").toUpperCase();
        ByteBuffer output = ByteBuffer.allocate(normalized.length() * 5 / 8);
        int buffer = 0;
        int bitsLeft = 0;
        for (char character : normalized.toCharArray()) {
            int digit = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".indexOf(character);
            if (digit < 0) {
                throw new IllegalArgumentException("Invalid Base32 secret.");
            }
            buffer = (buffer << 5) | digit;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                output.put((byte) (buffer >> (bitsLeft - 8)));
                bitsLeft -= 8;
            }
        }
        byte[] result = new byte[output.position()];
        output.flip();
        output.get(result);
        return result;
    }

    private String encode(String value) {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
