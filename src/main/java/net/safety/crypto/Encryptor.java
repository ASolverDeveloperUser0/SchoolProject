package net.safety.crypto;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.interfaces.DHPublicKey;
import javax.crypto.spec.DHParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;


public class Encryptor {
   private PublicKey publicKey;
   private KeyPair pair;
   private byte[] key_second_person;
   private static final Logger logger = LogManager.getLogger(Encryptor.class);

    public void generate(){
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("DH");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            this.pair = pair;
            publicKey = pair.getPublic();
        } catch (Exception e){
            logger.error(e);
        }
    }

    public void generate(byte[] DHPublicKey){
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("DH");
            X509EncodedKeySpec spec = new X509EncodedKeySpec(DHPublicKey);
            PublicKey publicKey = keyFactory.generatePublic(spec);

            DHParameterSpec param = ((javax.crypto.interfaces.DHPublicKey) publicKey).getParams();

            KeyPairGenerator generator = KeyPairGenerator.getInstance("DH");
            generator.initialize(param);
            KeyPair pair = generator.generateKeyPair();

            this.pair = pair;
            this.publicKey = pair.getPublic();

        }  catch (Exception e){
            logger.error(e);
        }
    }

    public PublicKey getPublicKey(){
        return publicKey;
    }

    public KeyPair getPair() {
        return pair;
    }

    public PrivateKey getPrivateKey(){
        if (pair != null) {
            return pair.getPrivate();
        }
        return null;
    }

    public PublicKey generateKey(byte[] key_second_person){
        try {
            if (key_second_person == null){
                logger.error("Байты ключ второго пользователя null");
                return null;
            }
            X509EncodedKeySpec spec = new X509EncodedKeySpec(key_second_person);
            KeyFactory factory = KeyFactory.getInstance("DH");

            return factory.generatePublic(spec);
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }

    public static PublicKey byteToPublicKey(byte[] key, String method){
        try {
            if (key == null){
                logger.error("Байты ключа null");
                return null;
            }
            X509EncodedKeySpec spec = new X509EncodedKeySpec(key);
            KeyFactory factory = KeyFactory.getInstance(method);
            return factory.generatePublic(spec);
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }

    public SecretKeySpec getSharedKey(byte[] key_second_person, PrivateKey privateKey){
        this.key_second_person = key_second_person;
        try {
            KeyAgreement agreement = KeyAgreement.getInstance("DH");
            agreement.init(privateKey);
            agreement.doPhase(generateKey(key_second_person), true);
            byte[] secret = agreement.generateSecret();

            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            return new SecretKeySpec(digest.digest(secret), "AES");
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }

    public byte[] solveMac(byte[] message){
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(getSharedKey(key_second_person, getPrivateKey()));
            return mac.doFinal(message);
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }

    public boolean isValidMac(SecretKeySpec sharedKey, byte[] encryptedMessage, byte[] sentMac){
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(sharedKey);
            byte[] mac_from_me = mac.doFinal(decrypt(encryptedMessage, sharedKey));
            return MessageDigest.isEqual(mac_from_me, sentMac);

        } catch (Exception e){
            logger.error(e);
            return false;
        }
    }

    public byte[] encrypt(byte[] message, SecretKey sharedKey){
        try {
            if (message.length == 0){
                logger.error("Длина передаваемого сообщения ноль");
                return null;
            }
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, sharedKey);
            return cipher.doFinal(message);
        } catch (Exception e){
            logger.error(" проблемы при шифровании", e);
            return null;
        }
    }

    public byte[] decrypt(byte[] encryptedMessage, SecretKey sharedKey){
        try{
            if (encryptedMessage.length == 0){
                logger.error("Длина передаваемого сообщения null");
                return null;
            }
            Cipher cipher = Cipher.getInstance("AES"); // стоило бы указать AES/ECB/PKCS5Padding - что-то вроде этого
            cipher.init(Cipher.DECRYPT_MODE, sharedKey);
            return cipher.doFinal(encryptedMessage);
        } catch (Exception e){
            logger.error(" проблема при расшифровке", e);
            return null;
        }
    }

}
