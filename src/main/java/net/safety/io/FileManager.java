package net.safety.io;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class FileManager {
    private static final Logger logger = LogManager.getLogger(FileManager.class);

    public FileManager(){
        try {
            if (!Files.exists(Path.of(getPathForLoading()))) { // Проверяю, есть ли папка загрузки. В противном случае создаю эту папку
                Files.createDirectory(Path.of(getPathForLoading()));
            }
            if (!Files.exists(Path.of(getSystemPath() + "\\logs.log"))){
                Files.createFile(Path.of(getSystemPath() + "\\logs.log"));
            }

        } catch (Exception e){
            logger.error(e);
        }
    }

    private String getPathForLoading(){
        return Paths.get("").toAbsolutePath() + "\\" + "Загрузки";
    }

    public static String getSystemPath(){
        return System.getProperty("user.dir");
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
