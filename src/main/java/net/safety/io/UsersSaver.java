package net.safety.io;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;


public class UsersSaver implements AutoCloseable{
    private static final Logger logger = LogManager.getLogger(UsersSaver.class);
    Connection connection;
    public UsersSaver(){
        try {
            if (!Files.exists(Path.of(FileManager.getSystemPath() + "\\DataBase\\Users.db"))) {
                Files.createFile(Path.of(FileManager.getSystemPath() + "\\DataBase\\Users.db"));
            }
        } catch (Exception e){
            logger.error(e);
        }

        try {
            Connection connection = DriverManager.getConnection(getPathForConnection());
            Statement statement = connection.createStatement();
            this.connection = connection;
            String createSQLTable = "CREATE TABLE IF NOT EXISTS Users (" +"\n" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," + "\n" +
                    "name TEXT NOT NULL, path TEXT NOT NULL, PublicKey TEXT NOT NULL);";

            statement.execute(createSQLTable);
            statement.close();

        } catch (Exception e){
            logger.error(e);
        }
    }

    public String getPathForConnection(){
        return "jdbc:sqlite:" + FileManager.getSystemPath() + "\\DataBase\\Users.db";
    }

    public void setUser(String name, String ip, String PublicKey){
        String method = "INSERT INTO Massages(name, path, PublicKey) VALUES(?, ?, ?)";
        try(PreparedStatement statement = connection.prepareStatement(method)){
            statement.setString(1, name);
            statement.setString(2, ip);
            statement.setString(3, PublicKey);
            statement.executeUpdate();
        } catch (Exception e){
            logger.error(e);
        }
    }

    public byte[] getHashPublicKey(){
        String method = "SELECT PublicKey FROM Users WHERE name = ?";
        try(PreparedStatement statement = connection.prepareStatement(method)){
            ResultSet set = statement.executeQuery(method);
            return set.getString("name").getBytes(StandardCharsets.UTF_8);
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
