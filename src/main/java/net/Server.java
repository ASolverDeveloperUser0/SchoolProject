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
    private PrivateKey privateKey;
    private final UsersSaver usersSaver = new UsersSaver();
    private boolean BoolSide = false;
    private boolean BoolUser = false;
    private boolean BoolKey = false;
    private byte[] DHPublicKey;

    private static String side = "SideA";
    public Server(FileManager fileManager, Encryptor encryptor, KeySaver keySaver, PrivateKey DHPrivateKey){ // обрабатывает данные от другого пользователя
        this.fileManager = fileManager;
        this.encryptor = encryptor;
        this.keySaver = keySaver;
        this.privateKey = DHPrivateKey;

        if (!FileManager.DoGenerate()) {
            ShredKey = keySaver.getSharedKey();
        }

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", Person.PORT), 0);
            server.createContext("/" + 127, new Handler()); // создаем способ чтения данных
            server.createContext("/user", new UserHandler());// вместо MyPath использовать PeerId
            server.createContext("/authorization", new Authorization());
            server.setExecutor(null);
            server.start();
            System.out.println("Сервер запущен");
            logger.info("Сервер запущен");
        } catch (Exception e) {
            logger.error(e);
        }
    }

    public Server(FileManager fileManager, Encryptor encryptor, KeySaver keySaver){ // обрабатывает данные от другого пользователя
        this.fileManager = fileManager;
        this.encryptor = encryptor;
        this.keySaver = keySaver;

        if (!FileManager.DoGenerate()) {
            ShredKey = keySaver.getSharedKey();
        }

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", Person.PORT), 0);
            server.createContext("/" + 127, new Handler()); // создаем способ чтения данных
            server.createContext("/user", new UserHandler());// вместо MyPath использовать PeerId
            server.createContext("/authorization", new Authorization());
            server.setExecutor(null);
            server.start();
            System.out.println("Сервер запущен");
            logger.info("Сервер запущен");
        } catch (Exception e) {
            logger.error(e);
        }
    }

    public static String getSide(){
        return side;
    }

    public byte[] getDHPublicKey() {
        return DHPublicKey;
    }

    class Handler implements HttpHandler { // класс для чтения данных

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())){
                try(InputStream input = exchange.getRequestBody();
                    OutputStream outputStream = exchange.getResponseBody()){ // получаю и читаю данные

                    if (exchange.getRequestHeaders().getFirst("Availability").equals("head")){
                        // нужно для того, чтобы проверить, включен ли сервер со стороны клиента
                        exchange.sendResponseHeaders(200, -1);
                        return; // проблема с java.io.IOException: headers already
                    }

                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("File")){
                        fileManager.loading(encryptor.decrypt(input.readAllBytes(), ShredKey),
                                exchange.getRequestHeaders().getFirst("FileName")); // расшифровываю и сохраняю
                        byte[] answer = "Ответ".getBytes();
                        exchange.sendResponseHeaders(200, answer.length);
                        outputStream.write(answer);
                        System.out.println("загружено");
                        return;
                    }
                    //exchange.sendResponseHeaders(404, -1); // если нет заголовков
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

                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("Token")){
                        Token token = new Token();
                        String name = exchange.getRequestHeaders().getFirst("User_name");
                        PublicKey publicKey = Encryptor.byteToPublicKey(usersSaver.getPublicKey(name), "EC");

                        if (usersSaver.getPublicKey(name) == null){ // здесь будут обрабатываться имена
                            throw new RuntimeException("Имя null");
                        }
                        if (token.isValidToken(new String(input.readAllBytes(), StandardCharsets.UTF_8), publicKey)){
                            exchange.sendResponseHeaders(200, -1);
                        }else {
                            exchange.sendResponseHeaders(403, -1);
                            return;
                        }
                    }

                    /* byte[] answer = "Ответ".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, answer.length);
                    outputStream.write(answer);

                     */
                    System.out.println("загружено");
                } catch (IOException e){
                    //exchange.sendResponseHeaders(500, -1);
                    logger.error(e);
                }
            }

            if ("GET".equals(exchange.getRequestMethod())){
                OutputStream stream = exchange.getResponseBody();
                if (exchange.getRequestHeaders().getFirst("Content-Type").equals("connecting")){
                    if (!(BoolUser && BoolSide)){
                        byte[] answer = "Вы не были авторизованы".getBytes(StandardCharsets.UTF_8);
                        exchange.sendResponseHeaders(401, answer.length);
                        stream.write(answer);
                        logger.error("401 - пользователь не был авторизован");
                        throw new RuntimeException("401 - пользователь не был авторизован");
                    }

                    byte[] accept = "accepted".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, accept.length);
                    stream.write(accept);
                }
                stream.close();
            }
        }
    }

    class Authorization implements HttpHandler{

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())){
                try(InputStream input = exchange.getRequestBody();
                OutputStream output = exchange.getResponseBody()){
                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("side")){
                        String side = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                        BoolSide = true;
                        if (side.equals("SideA")){
                            Server.side = "SideB";
                            byte[] answer = "SideA".getBytes(StandardCharsets.UTF_8);
                            exchange.sendResponseHeaders(200, answer.length);
                            output.write(answer);
                        }
                       // exchange.sendResponseHeaders(200, -1);
                    }

                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("user")){
                        BoolUser = true;
                        String name = exchange.getRequestHeaders().getFirst("Name");
                        String IP = exchange.getRequestHeaders().getFirst("IP");
                        String key = new String(Base64.getDecoder().decode(input.readAllBytes()), StandardCharsets.UTF_8);
                        usersSaver.setUser(name, IP, key); // надо проверить, правильно ли я сохраняю ключ
                        exchange.sendResponseHeaders(200, -1);
                    }

                    if (exchange.getRequestHeaders().getFirst("Content-Type").equals("publicKeyForSecret")){
                        BoolKey = true;
                        if (Server.side.equals("SideA")){
                            byte[] bytes = input.readAllBytes();
                            ShredKey = encryptor.getSharedKey(bytes, privateKey);
                            keySaver.saveSharedKey(ShredKey);
                        } else {
                            DHPublicKey = input.readAllBytes();
                        }
                    }

                    if (!(BoolSide && BoolUser && BoolKey)){
                        System.out.println(BoolUser);
                        System.out.println(BoolSide);
                        System.out.println(BoolKey);
                        System.out.println(Server.side);
                        if (!BoolUser){
                            logger.error("401 - Данные пользователя были отправлены не полностью или не были отправлены вообще");
                        }
                        if (!BoolSide){
                            logger.error("401 - Данные о инициативе клиента не были отправлены или были отправлены неправильно");
                        }
                        if (!BoolKey){
                            logger.error("401 - Был отправлен неправильный ключ или не был отправлен вообще");
                        }
                        //throw new RuntimeException("401 - не была переда нужная информация");
                    }

                    byte[] accept = "accepted".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, accept.length);
                    output.write(accept);

                } catch (Exception e){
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
