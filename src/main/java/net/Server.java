package net;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import net.safety.crypto.Encryptor;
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

public class Server {
    private static final Logger logger = LogManager.getLogger(Server.class);
    private final FileManager fileManager = new FileManager();
    private final Encryptor encryptor = new Encryptor();
    private SecretKey ShredKey;
    private final KeySaver keySaver;
    private final PrivateKey privateKey;
    private final UsersSaver usersSaver = new UsersSaver();
    public Server(KeySaver keySaver, PrivateKey privateKey){ // обрабатывает данные от другого пользователя
        this.keySaver = keySaver;
        this.privateKey = privateKey;

        if (!KeySaver.doGenerate()){
            ShredKey = keySaver.getSharedKey();
        }
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", Person.PORT), 0);
            server.createContext("/" + 127, new Handler()); // создаем способ чтения данных
            server.createContext("/user", new UserHandler());
            // вместо MyPath использовать PeerId
            server.setExecutor(null);
            server.start();

            logger.info("Сервер запущен");
        } catch (Exception e){
            logger.error(e);
        }
    }
    class Handler implements HttpHandler { // класс для чтения данных

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())){
                try(InputStream input = exchange.getRequestBody();
                    OutputStream outputStream = exchange.getResponseBody()){ // получаю и читаю данные

                    if (exchange.getRequestHeaders().getFirst("HEAD").equals("head")){
                        exchange.sendResponseHeaders(200, 0);
                    }

                    fileManager.loading(encryptor.decrypt(input.readAllBytes(), ShredKey),
                            exchange.getRequestHeaders().getFirst("FileName")); // расшифровываю и сохраняю
                    byte[] answer = "Ответ".getBytes();
                    exchange.sendResponseHeaders(200, answer.length);
                    outputStream.write(answer);
                    System.out.println("загружено");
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
                        ShredKey = encryptor.getSharedKey(input.readAllBytes(), privateKey);
                        keySaver.saveSharedKey(ShredKey);
                    }
                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("user")){
                        String name = exchange.getRequestHeaders().getFirst("Name");
                        String IP = exchange.getRequestHeaders().getFirst("IP");
                        String key = input.toString();
                        usersSaver.setUser(name, IP, key);
                    }
                    System.out.println("загружено");
                } catch (IOException e){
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
