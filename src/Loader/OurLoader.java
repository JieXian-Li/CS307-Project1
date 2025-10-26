package Loader;//
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Properties;
import java.sql.*;//
public class OurLoader {
    private static String host = "localhost";
    private static String dbname = "lab";
    private static String user = "postgres";
    private static String pwd = "24680@Wyc";
    private static String port = "5432";
    private static Connection con = null;
    private static PreparedStatement userstmt = null;
    private static PreparedStatement userfollowingstmt = null;
    private static PreparedStatement  userfollowersstmt = null;
    private static PreparedStatement userfavoritestmt = null;
    private static PreparedStatement  userlikereviewsstmt = null;
    private static PreparedStatement  recipestmt = null;
    private static PreparedStatement  recipekeywordsstmt = null;
    private static PreparedStatement  recipeingredientsstmt = null;
    private static PreparedStatement  recipenutritionstmt = null;
    private static PreparedStatement  recipestaticsstmt = null;
    private static PreparedStatement  recipedescriptionsstmt = null;
    private static PreparedStatement  recipetimesstmt = null;
    private static PreparedStatement  reviewstmt = null;
    public static void main(String[] args) {
        String[] csvPaths = {
                "C:\\Users\\MR\\IdeaProjects\\lab0\\data\\user.csv",
                "C:\\Users\\MR\\IdeaProjects\\lab0\\data\\recipes.csv",
                "C:\\Users\\MR\\IdeaProjects\\lab0\\data\\reviews.csv",
        };
        readofusers(csvPaths[0]);
        readofrecipes(csvPaths[1]);
        readofreviews(csvPaths[2]);
    }
    private static void readofusers(String csvPaths) {
        int i = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(csvPaths))) {
            String line;
            boolean isHeader = true;  // 跳过表头
            while ((line = br.readLine()) != null) {
                i++;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                String[] columns = line.split(",");
                System.out.println(i);
                System.out.println(columns[0] + columns[1]+columns[2]+columns[3]+columns[4]+columns[5]+columns[6]+columns[7]);
                if (i==100) {
                    System.exit(0);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
    }
    private static void readofrecipes(String csvPaths) {
        int i = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(csvPaths))) {
            String line;
            boolean isHeader = true;  // 跳过表头
            while ((line = br.readLine()) != null) {
                i++;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                String[] columns = line.split(",");
                System.out.println(i);
                System.out.println(columns[0] + columns[1]+columns[2]+columns[3]+columns[4]+columns[5]+columns[6]+columns[7]);
                if (i==100) {
                    System.exit(0);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
    }
    private static void readofreviews(String csvPaths) {
        int i = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(csvPaths))) {
            String line;
            boolean isHeader = true;  // 跳过表头
            while ((line = br.readLine()) != null) {
                i++;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                String[] columns = line.split(",");
                System.out.println(i);
                System.out.println(columns[0] + columns[1]+columns[2]+columns[3]+columns[4]+columns[5]+columns[6]+columns[7]);
                if (i==100) {
                    System.exit(0);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
    }
    private static void opendatabase(){
        try {
            Class.forName("org.postgresql.Driver");
        } catch(Exception e) {
            System.err.println("Cannot find the Postgres driver. Check CLASSPATH.");
            System.exit(1);
        }
        String url = "jdbc:postgresql://" + host + "/" + dbname;
        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", pwd);
        try {
            con = DriverManager.getConnection(url, props);
            con.setAutoCommit(false);
        } catch (SQLException e) {
            System.err.println("Database connection failed");
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }
}
