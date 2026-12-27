package net.safety.io;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Calendar;

public class FileManager {
    private static final Logger logger = LogManager.getLogger(FileManager.class);
    private final Calendar calendar = Calendar.getInstance();
    private static boolean doGenerate = false;

    public FileManager(){
        try {
            if (!Files.exists(Path.of(getPathForLoading()))) { // Проверяю, есть ли папка загрузки. В противном случае создаю эту папку
                Files.createDirectory(Path.of(getPathForLoading()));
            }
            if (!Files.exists(Path.of(getSystemPath() + "\\logs.log"))){
                Files.createFile(Path.of(getSystemPath() + "\\logs.log"));
            }

            if (!Files.exists(Path.of(getSystemPath() + "\\" + "Password"))){
                Files.createDirectory(Path.of(getSystemPath() + "\\" + "Password"));
            }

            if (!Files.exists(Path.of(getPathToPassword()))){
                Files.createFile(Path.of(getPathToPassword()));
            }

            if (!Files.exists(Path.of(getPathToKeyStore()))){
                Files.createFile(Path.of(getPathToKeyStore()));
            }

            if (!Files.exists(Path.of(FileManager.getSystemPath() + "\\DataBase"))) {
                Files.createDirectory(Path.of(FileManager.getSystemPath() + "\\DataBase"));
            }

            if (!Files.exists(Path.of(FileManager.getSystemPath() + "\\DataBase\\" + calendar.get(Calendar.YEAR)))){
                Files.createDirectory(Path.of(FileManager.getSystemPath() + "\\DataBase\\" + calendar.get(Calendar.YEAR)));
            }

            if (!Files.exists(Path.of(FileManager.getSystemPath() + "\\DataBase\\" + calendar.get(Calendar.YEAR)
                    + "\\" + calendar.get(Calendar.MONTH)))){
                Files.createDirectory(Path.of(FileManager.getSystemPath() + "\\DataBase\\" + calendar.get(Calendar.YEAR)
                        + "\\" + calendar.get(Calendar.MONTH)));
            }
            if (!Files.exists(Path.of(getPath(calendar)))){
                Files.createFile(Path.of(getPath(calendar)));
            }

            if (!Files.exists(Path.of(getSystemPath() + "\\DataBase"))) {
                Files.createDirectory(Path.of(getSystemPath() + "\\DataBase"));
            }
            if (!Files.exists(Path.of(getSystemPath() + "\\DataBase\\Users.db"))) {
                Files.createFile(Path.of(getSystemPath() + "\\DataBase\\Users.db"));
            }

            if (Files.size(Path.of(FileManager.getPathToPassword())) == 0 && Files.size(Path.of(FileManager.getPathToKeyStore())) == 0){
                doGenerate = true;
            }

        } catch (Exception e){
            logger.error(e);
        }
    }

    public static boolean DoGenerate(){
        return doGenerate;
    }

    private String getPathForLoading(){
        return Paths.get("").toAbsolutePath() + "\\" + "Загрузки";
    }

    public static String getSystemPath(){
        return System.getProperty("user.dir");
    }

    public static String getPathToPassword(){
        return getSystemPath() + "\\" + "Password\\DoNotDelete!.txt";
    }

    public static String getPathToKeyStore(){
        return getSystemPath() + "\\Password\\KeyStore.p12";
    }

    public static String getPath(Calendar calendar){
        return getSystemPath() + "\\DataBase\\" + calendar.get(Calendar.YEAR) +
                "\\" + calendar.get(Calendar.MONTH) + "\\" + calendar.get(Calendar.DAY_OF_MONTH) + ".db";
    }

    public static String getPathForConnection(Calendar calendar){
        return "jdbc:sqlite:" + getSystemPath() + "\\DataBase\\" + calendar.get(Calendar.YEAR) +
                "\\" + calendar.get(Calendar.MONTH) + "\\" + calendar.get(Calendar.DAY_OF_MONTH) + ".db";
    }

    public static String getPathForConnection(){
        return "jdbc:sqlite:" + getSystemPath() + "\\DataBase\\Users.db";
    }

    public void loading(byte[] bytes, String fullName){ // скачиваю файл от другого пользователя в загрузки
        try (FileOutputStream output = new FileOutputStream(getPathForLoading() + "/" + fullName)) {
            if (bytes.length > 0) {
                output.write(bytes);
            }

            System.out.println("Сохранено в загрузки");
            logger.info("Успешно сохранено");
        } catch (IOException e) {
            logger.error(e);
        }
    }

    public byte[] read(Path path_to_file){ // читаю для client
        try(FileInputStream input = new FileInputStream(path_to_file.toString())){
            return input.readAllBytes();
        } catch (IOException e){
            logger.error(e + " (Возникла ошибка при чтении для Client)");
            return null;
        }
    }

    public static void printTitleForAPI(){
        try(FileReader reader = new FileReader("D:\\Вадим\\Java\\Project\\P2P\\src\\main\\resources\\RayC.txt");
            BufferedReader bufferedReader = new BufferedReader(reader)){
            while (bufferedReader.ready()){
                System.out.println(bufferedReader.readLine());
            }
        } catch (Exception e){
            logger.error(e + " Ошибка при чтении титула");
        }
    }
}
