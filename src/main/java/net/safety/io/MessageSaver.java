package net.safety.io;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Calendar;

public class MessageSaver implements AutoCloseable{ // надо еще конкретного пользователя прикрутить
   private Connection connection;
   private Calendar calendar = Calendar.getInstance();
   public static final Logger logger = LogManager.getLogger(MessageSaver.class);

    public MessageSaver(){ // для текущего дня
        try {
            Connection connection = DriverManager.getConnection(FileManager.getPathForConnection(calendar));
            Statement statement = connection.createStatement();
            this.connection = connection;
            String createSQLTable = "CREATE TABLE IF NOT EXISTS Massages (" +"\n" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," + "\n" +
                    "message TEXT NOT NULL, time TEXT NOT NULL);";

            statement.execute(createSQLTable);
            statement.close();

        } catch (Exception e){
            logger.error(e);
        }
    }

    public MessageSaver(Calendar calendar){ // для конкретной даты
        this.calendar = calendar;
        try {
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
            if (!Files.exists(Path.of(FileManager.getPath(calendar)))){
                Files.createFile(Path.of(FileManager.getPath(calendar)));
            }
        } catch (IOException e){
            logger.error(e);
        }
        try {
            Connection connection = DriverManager.getConnection(FileManager.getPathForConnection(calendar));
            Statement statement = connection.createStatement();
            this.connection = connection;
            String createSQLTable = "CREATE TABLE IF NOT EXISTS Massages (" +"\n" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," + "\n" +
                    "message TEXT NOT NULL, time TEXT NOT NULL);";

            statement.execute(createSQLTable);
            statement.close();

        } catch (Exception e){
            logger.error(e);
        }
    }
    public void setMessage(String text, LocalTime time){
        String method = "INSERT INTO Massages(message, time) VALUES(?, ?)";
        try(PreparedStatement statement = connection.prepareStatement(method)){
            statement.setString(1, text);
            statement.setString(2, time.getHour() + ":" + time.getMinute());
            statement.executeUpdate();
        } catch (Exception e){
            logger.error(e);
        }
    }

    public ArrayList<String> getMessage(){
        String method = "SELECT message FROM Massages";
        try(Statement statement = connection.createStatement()){
            ResultSet set = statement.executeQuery(method);
            ArrayList<String> result = new ArrayList<>();
            while (set.next()){
                result.add(set.getString("message"));
            }
            return result;
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }

    public ArrayList<String> getTime(){
        String method = "SELECT time FROM Massages";
        try(Statement statement = connection.createStatement()){
            ResultSet set = statement.executeQuery(method);
            ArrayList<String> result = new ArrayList<>();
            while (set.next()){
                result.add(set.getString("time"));
            }
            return result;
        } catch (Exception e){
            logger.error(e);
            return null;
        }
    }

    @Override
    public void close() throws Exception {
        connection.close();
    }
}
