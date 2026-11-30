package com.nijatva.ai;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.Charset;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * One secret, encrypted with a key the app cannot read out of the device.
 *
 * <p>The AES key lives in AndroidKeyStore and never leaves it; only the ciphertext is written
 * to preferences. Losing the keystore (a factory reset, a restore to another phone) means the
 * stored key is gone and the user types it again — which is the correct behaviour.
 */
final class SecurePrefs {

    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String ALIAS = "nijatva_ai_secret";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String PREFS = "nijatva_ai_secrets";
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private SecurePrefs() {
    }

    static void put(Context context, String name, String value) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey());
            byte[] encrypted = cipher.doFinal(value.getBytes(UTF8));
            byte[] iv = cipher.getIV();
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            prefs(context).edit()
                    .putString(name, Base64.encodeToString(payload, Base64.NO_WRAP))
                    .apply();
        } catch (Exception e) {
            // Better to store nothing than to store a key in the clear.
            prefs(context).edit().remove(name).apply();
        }
    }

    static String get(Context context, String name) {
        String stored = prefs(context).getString(name, null);
        if (stored == null) {
            return null;
        }
        try {
            byte[] payload = Base64.decode(stored, Base64.NO_WRAP);
            if (payload.length <= IV_BYTES) {
                return null;
            }
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), new GCMParameterSpec(TAG_BITS, payload, 0, IV_BYTES));
            byte[] plain = cipher.doFinal(payload, IV_BYTES, payload.length - IV_BYTES);
            return new String(plain, UTF8);
        } catch (Exception e) {
            return null;
        }
    }

    static void remove(Context context, String name) {
        prefs(context).edit().remove(name).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static SecretKey secretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(ALIAS)) {
            return (SecretKey) keyStore.getKey(ALIAS, null);
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }
}
