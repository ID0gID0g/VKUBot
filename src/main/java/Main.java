import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class Main {
    public static void main(String[] args) {
        String token = null;
        int id = 0;
        try {
            Properties property = new Properties();
            FileInputStream file = new FileInputStream("src/main/resources/config.properties");
            property.load(file);
            id = Integer.parseInt(property.getProperty("userId"));
            token = property.getProperty("userToken");
        } catch (IOException ignored) {}

        UBot bot = new UBot(token, id);
        bot.start();
    }
}
