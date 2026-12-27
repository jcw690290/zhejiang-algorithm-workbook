package com.jcw690290.zjalgorithm;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.io.IOException;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;

/** Only the IV and authenticated ciphertext leave Android Keystore's crypto API. */
final class Vault {
    private static final String ALIAS="zj.algorithm.tutor.v1";
    private final SharedPreferences prefs;
    Vault(Context app){prefs=app.getSharedPreferences("tutor.v1",Context.MODE_PRIVATE);}
    static boolean supported(){return Build.VERSION.SDK_INT>=23;}
    private static KeyStore store() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);return store;
    }
    private static SecretKey secret(boolean create) throws Exception {
        KeyStore store=store();
        if(store.containsAlias(ALIAS))return (SecretKey)store.getKey(ALIAS,null);
        if(!create)throw new IOException();
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
    JSONObject load() throws Exception {
        if(!prefs.contains("sealed"))return null;
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,secret(false),new GCMParameterSpec(128,
            Base64.decode(prefs.getString("iv",""),Base64.NO_WRAP)));
        byte[] bytes=c.doFinal(Base64.decode(prefs.getString("sealed",""),Base64.NO_WRAP));
        return new JSONObject(new String(bytes,"UTF-8"));
    }
    void save(String endpoint,String model,String token) throws Exception {
        if(!supported())throw new IOException();
        // Encrypt the three together, so changing the server cannot reuse the saved token.
        byte[] data=new JSONObject().put("url",endpoint).put("model",model).put("token",token)
            .toString().getBytes("UTF-8");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,secret(true));
        String ciphertext=Base64.encodeToString(c.doFinal(data),Base64.NO_WRAP);
        if(!prefs.edit().putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP))
            .putString("sealed",ciphertext).commit())throw new IOException();
    }
    void clear() throws Exception {
        if(supported()){
            KeyStore store=store();
            if(store.containsAlias(ALIAS))store.deleteEntry(ALIAS);
        }
        if(!prefs.edit().clear().commit())throw new IOException();
    }
}
