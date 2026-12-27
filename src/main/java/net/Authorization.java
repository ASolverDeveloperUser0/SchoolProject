package net;

import net.safety.crypto.Encryptor;
import net.safety.crypto.Token;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.util.Base64;

public class Authorization {
    private static final Logger logger = LogManager.getLogger(Authorization.class);
    private static String side = "SideA";
    private final HttpClient client = HttpClient.newHttpClient();
    private Encryptor encryptor;

    public Authorization(String ip, Token token, String name){
        if (MayIConnect(ip)){
            Encryptor encryptor = new Encryptor();
            encryptor.generate();

            this.encryptor = encryptor;
            sendPublicKey(encryptor.getPublicKey(), ip);
            sendUserData(token, name, ip);
        }
    }

    public Authorization(String ip, byte[] DHPublicKey, Token token, String name){
        if (MayIConnect(ip)){
            Encryptor encryptor = new Encryptor();
            encryptor.generate(DHPublicKey);

            this.encryptor = encryptor;
            sendPublicKey(encryptor.getPublicKey(), ip);
            sendUserData(token, name, ip);
        }
    }

    public Encryptor getEncryptor(){
        return encryptor;
    }

    public static void setSide(String side){
        Authorization.side = side;
    }

    private boolean MayIConnect(String ip){
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8001/authorization"))
                    .header("Content-Type", "connecting")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200 && new String(response.body().getBytes(), StandardCharsets.UTF_8)
                    .equals("accepted");
        } catch (Exception e){
            logger.error(e);
            return false;
        }
    }

    private void sendUserData(Token token, String name, String ip){
        try {
            String key = Base64.getEncoder().encodeToString(token.getPublicKey().getEncoded());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8001/authorization"))
                    .header("Content-Type", "user")
                    .header("Name", name)
                    .header("IP", ip)
                    .POST(HttpRequest.BodyPublishers.ofString(key))
                    .build();

            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            logger.info("Статус: " + response.statusCode() +  " публичный ключ для токена отправлен");

        } catch (Exception e){
            logger.error(" Возникла ошибка при данных этого пользователя", e);
        }
    }

    private void sendPublicKey(PublicKey DHPublicKey, String ip){
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8001/authorization"))
                    .header("Content-Type", "publicKeyForSecret")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(DHPublicKey.getEncoded()))
                    .build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            logger.info("Статус: " + response.statusCode() +  " отправлено");

        } catch (Exception e){
            logger.error(" Возникла ошибка при отправке ключа", e);
        }
    }

}
