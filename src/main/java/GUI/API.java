package GUI;

import net.Person;
import net.Server;
import net.safety.crypto.Encryptor;
import net.safety.io.FileManager;
import net.safety.io.KeySaver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.PrivateKey;
import java.util.Scanner;

public class API {
    Person person;
    KeySaver keySaver;
    PrivateKey privateKey;
    public API(KeySaver keySaver, PrivateKey privateKey){
        this.keySaver = keySaver;
        this.privateKey = privateKey;
    }
    public void start(Action action){
        Scanner scanner = new Scanner(System.in);
        String line = "";
        while (!line.equals("stop")){
            System.out.print(">");
            line = scanner.next();
            if (line.equals("send")){
                System.out.print("Пожалуйста, введите путь к файлу: ");
                String path = scanner.next();
                person.client(Path.of(path));
            }

            if (line.equals("start")){
                System.out.print("Введите IP адресата: ");
                String IP = scanner.next();
                System.out.print("Введите ваше имя: ");
                String ownName = scanner.next();
                this.person = action.Do(IP, ownName);
            }

            if (line.equals("ServerStart")){
                Server server = new Server(keySaver, privateKey);
            }

            if (line.equals("getPath")){
                System.out.println(System.getProperty("user.dir"));
            }
        }
        System.out.println("завершено");
    }
}
