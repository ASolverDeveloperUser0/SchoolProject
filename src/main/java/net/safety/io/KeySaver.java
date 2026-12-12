package net.safety.io;

import com.github.windpapi4j.WinDPAPI;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;

public class KeySaver {
    private KeyStore keyStore;
    private char[] password;
    private static final Logger logger = LogManager.getLogger(KeySaver.class);
    public KeySaver(){
        try {
            if (!Files.exists(Path.of(FileManager.getSystemPath() + "\\" + "Password"))){
                Files.createDirectory(Path.of(FileManager.getSystemPath() + "\\" + "Password"));
            }

            if (!Files.exists(Path.of(getPathToPassword()))){
                Files.createFile(Path.of(getPathToPassword()));
            }// проверка, существует ли такая папка и файл

            if (!Files.exists(Path.of(getPathToKeyStore()))){
                Files.createFile(Path.of(getPathToKeyStore()));
            }

            if (doGenerate()) {
                KeyStore keyStore = KeyStore.getInstance("PKCS12");
                KeyGenerator key = KeyGenerator.getInstance("AES");
                char[] secretKey = key.generateKey().toString().toCharArray();
                password = secretKey;
                keyStore.load(null, secretKey); // создаю хранилище ключей
                this.keyStore = keyStore;

                savePassword(secretKey);
            } else {
                KeyStore keyStore = KeyStore.getInstance("PKCS12");
                getKeyStore(keyStore, getPassword());
                password = getPassword();
                this.keyStore = keyStore;
            }
        } catch (Exception e){
            logger.error(e);
        }
    }

    public static boolean doGenerate(){
        try {
            return Files.size(Path.of(getPathToPassword())) == 0 || Files.size(Path.of(getPathToKeyStore())) == 0;
        } catch (Exception e){
            logger.error(e);
            return false;
        }
    }

    public static String getPathToPassword(){
        return FileManager.getSystemPath() + "\\" + "Password\\DoNotDelete!.txt";
    }

    public static String getPathToKeyStore(){
        return FileManager.getSystemPath() + "\\Password\\KeyStore.p12";
    }

    private void saveKeyStore(KeyStore keyStore, char[] pass){ // сохраняю сам KeyStore
        try(FileOutputStream output = new FileOutputStream(getPathToKeyStore())){
            keyStore.store(output, pass);
        } catch (Exception e){
            logger.error(e);
        }
    }

    private void getKeyStore(KeyStore keyStore, char[] pass){ // получаю KeyStore
        try(FileInputStream input = new FileInputStream(getPathToKeyStore())){
            keyStore.load(input, pass);
        } catch (Exception e){
            logger.error(e);
        }
    }

    public void savePassword(char[] password){ // сохраняю пароль к KeyStore
        try {
            if (WinDPAPI.isPlatformSupported()) { // WinDPAPI - инструмент для шифрования пароля, приуроченного к учетной записи Windows
                WinDPAPI win = WinDPAPI.newInstance(WinDPAPI.CryptProtectFlag.CRYPTPROTECT_UI_FORBIDDEN);
                byte[] savedPassword = win.protectData(new String(password).getBytes());

                FileOutputStream output = new FileOutputStream(getPathToPassword());
                output.write(savedPassword);
                output.close();
            }
        } catch (Exception e){
            logger.error(e);
        }
    }

    public char[] getPassword(){ // получаю пароль к KeyStore из файла
        try {
            FileInputStream input = new FileInputStream(getPathToPassword());
            byte[] decoded = input.readAllBytes();
            input.close();
            WinDPAPI win = WinDPAPI.newInstance(WinDPAPI.CryptProtectFlag.CRYPTPROTECT_UI_FORBIDDEN);
            // WinDPAPI инструмент Windows для шифрования пароля и/или сообщения
            return new String(win.unprotectData(decoded), StandardCharsets.UTF_8).toCharArray();
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }

    public void saveSharedKey(SecretKey secretKey){ // сохраняю общий секрет в KeyStore
        try {
            KeyStore.SecretKeyEntry entry = new KeyStore.SecretKeyEntry(secretKey);
            KeyStore.ProtectionParameter parameter = new KeyStore.PasswordProtection(password);
            //KeyStore - встроенное хранилище ключей
            keyStore.setEntry("shared-key-alias", entry, parameter);
            // Shared-key-alias - использую просто для обращения. Сертификат здесь не требуется
            saveKeyStore(keyStore, password);
        } catch (Exception e){
            logger.error(e);
        }
    }

    public SecretKey getSharedKey(){ // читаю из KeyStore
        try {
            return (SecretKey) keyStore.getKey("shared-key-alias", password);
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }

    public void savePrivateKey(PrivateKey key, X509Certificate certificate){ // сохраняю ключ для токена
        try {
            keyStore.setKeyEntry("private-alias", key, password,
                    new X509Certificate[]{certificate});
            saveKeyStore(keyStore, password);
        } catch (Exception e){
            logger.error(e);
        }
    }

    public PrivateKey getPrivateKey(){ // получаю приватный ключ токена
        try{
           return (PrivateKey) keyStore.getKey("private-alias", password);
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }

    public PublicKey getPublicKey(){
        try {
            return keyStore.getCertificate("private-alias").getPublicKey();
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }
}
