import GUI.API;

import net.Person;
import net.safety.crypto.Encryptor;
import net.safety.crypto.Token;
import net.safety.io.KeySaver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;


public class Main {
    public static void main(String[] args) {
        System.setProperty("log.path", (System.getProperty("user.dir") + "\\logs.log"));
        Logger logger = LogManager.getLogger(Main.class);
        logger.info("Приложение запущено");
        KeySaver keySaver = new KeySaver();
        System.out.println(KeySaver.doGenerate());
        try {
            System.out.println(Files.size(Path.of("D:\\Вадим\\Java\\Project\\P2P\\Password\\DoNotDelete!.txt")));
        } catch (Exception e){
            throw new RuntimeException(e);
        }
        Token token = new Token();
        Encryptor encryptor = new Encryptor();

        if (KeySaver.doGenerate()){
            encryptor.generate(); // сделал без конструктора, чтобы лишний раз не генерировались ключи
            token.generate();
        }
        API api = new API(keySaver, encryptor.getPrivateKey());
        api.start(((ip, ownName) -> {
            Person person = new Person(keySaver, encryptor, token, ownName, ip);
            return person;
        }));

        keySaver.savePassword();
    }

  /*  @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(FileManager.getSystemPath() +
                "\\src\\main\\java\\GUI\\ButtonForFiles.fxml"));
        Parent parent = loader.load();
        Scene scene = new Scene(parent);

        stage.setScene(scene);
        stage.show();
    }

   */
}
