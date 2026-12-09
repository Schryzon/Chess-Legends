package chesslegends.infrastructure.dao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class PinHasher {

    public static final int PIN_LENGTH = 4;
    public static final int HASH_LENGTH = 64;

    private static final String ALGORITHM = "SHA-256";

    private PinHasher() {
    }

    public static boolean isValidPin(String pin) {
        if (pin == null || pin.length() != PIN_LENGTH) {
            return false;
        }
        for (int i = 0; i < pin.length(); i++) {
            if (pin.charAt(i) < '0' || pin.charAt(i) > '9') {
                return false;
            }
        }
        return true;
    }

    public static String hash(String pin) {
        if (!isValidPin(pin)) {
            throw new IllegalArgumentException("PIN must be exactly " + PIN_LENGTH + " digits");
        }
        byte[] digest = newDigest().digest(pin.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }

    // Constant-time comparison so login timing does not leak how many hex chars matched.
    public static boolean matches(String pin, String storedHash) {
        if (!isValidPin(pin) || storedHash == null || storedHash.length() != HASH_LENGTH) {
            return false;
        }
        byte[] expected = storedHash.toLowerCase().getBytes(StandardCharsets.US_ASCII);
        byte[] actual = hash(pin).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual);
    }

    private static MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance(ALGORITHM);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available in this JDK", ex);
        }
    }
}
