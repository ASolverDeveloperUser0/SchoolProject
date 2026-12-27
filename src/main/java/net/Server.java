package net;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import net.safety.crypto.Encryptor;
import net.safety.crypto.Token;
import net.safety.io.FileManager;
import net.safety.io.KeySaver;
import net.safety.io.UsersSaver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {
    private static final Logger logger = LogManager.getLogger(Server.class);
    private final FileManager fileManager;
    private final Encryptor encryptor;
    private SecretKey ShredKey;
    private final KeySaver keySaver;
    private final PrivateKey privateKey;
    private final UsersSaver usersSaver = new UsersSaver();
    public Server(FileManager fileManager, Encryptor encryptor, KeySaver keySaver, PrivateKey privateKey){ // обрабатывает данные от другого пользователя
        this.fileManager = fileManager;
        this.encryptor = encryptor;
        this.keySaver = keySaver;
        this.privateKey = privateKey;

        if (!FileManager.DoGenerate()) {
            ShredKey = keySaver.getSharedKey();
        }

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", Person.PORT), 0);
            server.createContext("/" + 127, new Handler()); // создаем способ чтения данных
            server.createContext("/user", new UserHandler());// вместо MyPath использовать PeerId
            server.setExecutor(null);server.start();
            System.out.println("Сервер запущен");
            logger.info("Сервер запущен");
        } catch (Exception e) {
            logger.error(e);
        }
    }
    class Handler implements HttpHandler { // класс для чтения данных

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())){
                try(InputStream input = exchange.getRequestBody();
                    OutputStream outputStream = exchange.getResponseBody()){ // получаю и читаю данные

                    if (exchange.getRequestHeaders().getFirst("Availability").equals("head")){
                        // нужно для того, чтобы проверить, включен ли сервер со стороны клиента
                        exchange.sendResponseHeaders(200, 0);
                    }

                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("File")){
                        fileManager.loading(encryptor.decrypt(input.readAllBytes(), ShredKey),
                                exchange.getRequestHeaders().getFirst("FileName")); // расшифровываю и сохраняю
                        byte[] answer = "Ответ".getBytes();
                        exchange.sendResponseHeaders(200, answer.length);
                        outputStream.write(answer);
                        System.out.println("загружено");
                    }
                    exchange.sendResponseHeaders(404, 0); // если нет заголовков
                } catch (IOException e){
                    logger.error(e);
                }
            }
        }
    }

    class UserHandler implements HttpHandler{

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())){
                try(InputStream input = exchange.getRequestBody();
                    OutputStream outputStream = exchange.getResponseBody()){ // получаю и читаю данные

                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("publicKeyForSecret")){
                        byte[] bytes = input.readAllBytes();
                        ShredKey = encryptor.getSharedKey(bytes, privateKey);
                        keySaver.saveSharedKey(ShredKey);
                    }
                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("user")){
                        String name = exchange.getRequestHeaders().getFirst("Name");
                        String IP = exchange.getRequestHeaders().getFirst("IP");
                        String key = new String(Base64.getDecoder().decode(input.readAllBytes()), StandardCharsets.UTF_8);
                        usersSaver.setUser(name, IP, key); // надо проверить, правильно ли я сохраняю ключ
                    }

                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("Token")){
                        Token token = new Token();
                        String name = exchange.getRequestHeaders().getFirst("User_name");
                        PublicKey publicKey = Encryptor.byteToPublicKey(usersSaver.getPublicKey(name), "EC");

                        if (usersSaver.getPublicKey(name) == null){ // здесь будут обрабатыватья имена
                            exchange.sendResponseHeaders(401, 0);
                            return;
                        }
                        if (token.isValidToken(new String(input.readAllBytes(), StandardCharsets.UTF_8), publicKey)){
                            exchange.sendResponseHeaders(200, 0);
                        }else {
                            exchange.sendResponseHeaders(403, 0);
                            return;
                        }
                    }

                    byte[] answer = "Ответ".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, answer.length);
                    outputStream.write(answer);
                    System.out.println("загружено");
                } catch (IOException e){
                    exchange.sendResponseHeaders(500, 0);
                    logger.error(e);
                }
            }

            if ("GET".equals(exchange.getRequestMethod())){
                OutputStream stream = exchange.getResponseBody();
                if (exchange.getRequestHeaders().getFirst("Content-Type").equals("connecting")){
                    byte[] accept = "accepted".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, accept.length);
                    stream.write(accept);
                }
                stream.close();
            }
        }
    }
}
