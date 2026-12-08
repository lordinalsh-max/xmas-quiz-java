package dev.xmasquiz.game;

import java.security.SecureRandom;

/**
 * Six-character join codes that are easy to read aloud and type on a phone. The alphabet
 * leaves out look-alikes (I/1, O/0). 32^6 ≈ 1 billion codes, so collisions are rare; the
 * service retries on one, and a unique constraint is the final guard.
 */
final class JoinCodes {

    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final int LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private JoinCodes() {
    }

    static String next() {
        var code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
