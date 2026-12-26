package net;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import net.safety.crypto.Encryptor;
import net.safety.crypto.Token;
import net.safety.io.FileManager;
import net.safety.io.KeySaver;
import net.safety.io.MessageSaver;
import net.safety.io.UsersSaver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.crypto.SecretKey;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Base64;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class Person {
    private static final Logger logger = LogManager.getLogger(Person.class); // класс для логирования
    public static final int PORT = 8001;
  private final FileManager fileManager = new FileManager();
  private final MessageSaver saver = new MessageSaver();
  private final LocalTime time = LocalTime.now();
  private final Encryptor encryptor;
  private SecretKey ShredKey;
  private final PublicKey publicKey;
  private final PrivateKey privateKey;
  private final String ip;

  private final HttpClient client;
  private final ScheduledExecutorService schedule;

  private boolean flag = false;
  private final Lock lock = new ReentrantLock();
  private final Condition condition = lock.newCondition();

    public Person(KeySaver keySaver, Encryptor encryptor, Token token, String ownName, String ip){
        this.ip = ip;
        System.out.println("Запущено");
        this.client = HttpClient.newHttpClient(); // создание нового client
        this.schedule = Executors.newSingleThreadScheduledExecutor(); // работа с потоками
        this.encryptor = encryptor;

        if (KeySaver.doGenerate()) { // если файлы с паролями не существуют
            System.out.println("If");
            keySaver.savePrivateKey(token.getPrivateKey(), token.getCertificate(token.getPublicKey()));

            publicKey = token.getPublicKey();
            privateKey = token.getPrivateKey();

            MayIConnect(token, ownName, ip);
            System.out.println("Соединение установлено");

        } else {
            System.out.println("Else");
            ShredKey = keySaver.getSharedKey();
            publicKey = keySaver.getPublicKey();
            privateKey = keySaver.getPrivateKey();

            connect(token, privateKey, publicKey, ownName);
        }

    }

    private boolean isAvailable(){ // проверяет, доступно ли сейчас устройство, к которому я подключаюсь
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8001/127"))
                    .header("Availability", "head")
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .timeout(Duration.ofSeconds(4))
                    .build();

            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            return (response.statusCode() >= 200 && response.statusCode() < 400);
        } catch (Exception e){
            return false;
        }
    }

    public boolean Wait(long wait){
        AtomicBoolean result = new AtomicBoolean(false);
        schedule.scheduleWithFixedDelay(() ->{
            try{
                boolean avl = isAvailable();
                boolean wasAvl = result.getAndSet(avl);

                result.set(avl && !wasAvl);

            } catch (Exception e){
                logger.error(e);
            }
        }, 0, wait, TimeUnit.SECONDS);

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            executor.submit(() -> {
                while (!Thread.currentThread().isInterrupted()) {
                    lock.lock();
                    try {
                        while (!flag) {
                            condition.await(); // Блокировка виртуального потока, без занятия потока ОС
                        }
                        flag = false; // Сброс для реакции на следующее изменение
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    } finally {
                        lock.unlock();
                    }
                    // Выполнение действия при выполнении условия
                }
            });
        } catch (Exception e){
            logger.error(e);
        }
        return result.get();
    }

    // нужно сделать метод для проверки состояния сети: другое устройство в сети или нет

    public void client(Path path_to_file){ // здесь я обращаюсь к другому пользователю
        logger.info("Отправка сообщения");
        byte[] message = encryptor.encrypt(fileManager.read(path_to_file), ShredKey); // кодирую сообщение
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8001/127"))
                    .header("Content-Type", "File")
                    .header("FileName", path_to_file.getFileName().toString())
                    .POST(HttpRequest.BodyPublishers.ofByteArray(message))
                    .build();

            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            logger.info("Статус: " + response.statusCode() +  " отправлено");

            saver.setMessage(path_to_file.toString(), time); // сохраняю путь к файлу

        } catch (Exception e){
            logger.error(e + " возникла ошибка при отправке или соединении");
        }
    }

    private void sendPublicKey(){
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8001/user"))
                    .header("Content-Type", "publicKeyForSecret")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(publicKey.getEncoded()))
                    .build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            logger.info("Статус: " + response.statusCode() +  " отправлено");

        } catch (Exception e){
            logger.error(e + " Возникла ошибка при отправке ключа");
        }
    }

    private void sendUserData(Token token, String name, String ip){
        try {
            String key = Base64.getEncoder().encodeToString(token.getPublicKey().getEncoded());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8001/user"))
                    .header("Content-Type", "user")
                    .header("Name", name)
                    .header("IP", ip)
                    .POST(HttpRequest.BodyPublishers.ofString(key))
                    .build();

            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            logger.info("Статус: " + response.statusCode() +  " публичный ключ для токена отправлен");

        } catch (Exception e){
            logger.error(e + " Возникла ошибка при данных этого пользователя");
        }
    }

    private void MayIConnect(Token token, String name, String ip){
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8001/user"))
                    .header("Content-Type", "connecting")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200 && new String(response.body().getBytes(), StandardCharsets.UTF_8)
                    .equals("accepted")){
                sendPublicKey();
                sendUserData(token, name, ip);
            }
        } catch (Exception e){
            logger.error(e);
        }
    }

    private void connect(Token token, PrivateKey privateKey, PublicKey publicKey, String name){
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8001/user"))
                    .header("Content-Type", "connecting")
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200 && new String(response.body().getBytes(), StandardCharsets.UTF_8)
                    .equals("accepted")) {
                HttpRequest httpRequest = HttpRequest.newBuilder()
                        .uri(URI.create("http://" + ip + ":8001/user"))
                        .header("Content-Type", "Token")
                        .header("User_name", name)
                        .POST(HttpRequest.BodyPublishers.ofByteArray(token.generateJWT(privateKey, publicKey)))
                        .build();
                HttpResponse<String> httpResponse = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());
                if (httpResponse.statusCode() != 200) {
                    logger.error("Была провалена идентификация личности " + httpResponse.statusCode());
                    client.close();

                }
            }
            } catch (Exception e){
            logger.error(e + " возникла ошибка при запросе на подключение");
        }
    }
}
