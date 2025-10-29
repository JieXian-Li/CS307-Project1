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
                "data/user.csv",
                "data/recipes.csv",
                "data/reviews.csv",
        };
        //readofusers(csvPaths[0]);
        readofrecipes(csvPaths[1]);
        //readofreviews(csvPaths[2]);
    }
    private static void readofusers(String csvPaths) {
        int i = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(csvPaths))) {
            String line;
            boolean isHeader = true;  // 跳过表头
            while ((line = br.readLine()) != null) {
                System.out.println(line);
                i++;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                String[] columns = line.split(",");
                int AuthorId = Integer.parseInt(columns[0]);
                String AuthorName = columns[1];
                String gender = columns[2];
                if (((gender.equals("Male"))||(gender.equals("Female")))==false) {
                    continue;
                }
                int age = Integer.parseInt(columns[3]);
                int s1 = Integer.parseInt(columns[4]);
                int s2 = Integer.parseInt(columns[5]);
                int[][] followers = new int[1][2];
                int[][] followings = new int[1][2];
                String[] followersId = new String[1];
                String[] followingsId = new String[1];
                String [] columns2 = line.split("\"\"\"");
                if (s1!=0 && s2!=0){
                    try {
                        followers = new int[s1][2];
                        followersId = columns2[1].split(",");
                        for (int j = 0; j < followers.length; j++) {
                            followers[j][0] = AuthorId;
                            if (j<followersId.length) {
                                followers[j][1] = Integer.parseInt(followersId[j]);
                            } else followers[j][1] = -1;
                        }
                        followings = new int[s2][2];
                        followingsId = columns2[3].split(",");
                        for (int j = 0; j < followings.length; j++) {
                            followings[j][0] = AuthorId;
                            if (j<followingsId.length) followings[j][1] = Integer.parseInt(followingsId[j]);
                            else followings[j][1] = -1;
                        }
                    } catch (Exception e){
                        int length = columns2.length;
                        if (length==3){
                            followers = new int[s1][2];
                            followersId = columns2[1].split(",");
                            for (int j = 0; j < followers.length; j++) {
                                followers[j][0] = AuthorId;
                                if (j<followersId.length) {
                                    followers[j][1] = Integer.parseInt(followersId[j]);
                                } else followers[j][1] = -1;
                            }
                            followings = new int[1][2];
                            followings[0][0] = AuthorId;
                            followings[0][1] = -1;
                        } else if (length==2){
                            followings = new int[s2][2];
                            followingsId = columns2[1].split(",");
                            for (int j = 0; j < followings.length; j++) {
                                followings[j][0] = AuthorId;
                                if (j<followingsId.length) followings[j][1] = Integer.parseInt(followingsId[j]);
                                else followings[j][1] = -1;
                            }
                            followers = new int[1][2];
                            followers[0][0] = AuthorId;
                            followers[0][1] = -1;
                        } else{
                            followings = new int[1][2];
                            followings[0][0] = AuthorId;
                            followings[0][1] = -1;
                            followers = new int[1][2];
                            followers[0][0] = AuthorId;
                            followers[0][1] = -1;
                        }
                    }
                } else if (s1==0 && s2==0){
                    followers = new int[1][2];
                    followers[0][0] = AuthorId;
                    followers[0][1] = -1;
                    followings = new int[1][2];
                    followings[0][0] = AuthorId;
                    followings[0][1] = -1;
                } else if (s1==0){
                    followers = new int[1][2];
                    followers[0][0] = AuthorId;
                    followers[0][1] = -1;
                    try {
                        followings = new int[s2][2];
                        followingsId = columns2[3].split(",");
                        for (int j = 0; j < followings.length; j++) {
                            followings[j][0] = AuthorId;
                            if (j<followingsId.length) followings[j][1] = Integer.parseInt(followingsId[j]);
                            else followings[j][1] = -1;
                        }
                    }catch (Exception e){
                        followings = new int[1][2];
                        followings[0][0] = AuthorId;
                        followings[0][1] = -1;
                    }
                } else{
                    followings = new int[1][2];
                    followings[0][0] = AuthorId;
                    followings[0][1] = -1;
                    try {
                        followers = new int[s1][2];
                        followersId = columns2[1].split(",");
                        for (int j = 0; j < followers.length; j++) {
                            followers[j][0] = AuthorId;
                            if (j<followersId.length) {
                                followers[j][1] = Integer.parseInt(followersId[j]);
                            } else followers[j][1] = -1;
                        }
                    } catch (Exception e){
                        followers = new int[1][2];
                        followers[0][0] = AuthorId;
                        followers[0][1] = -1;
                    }
                }
                System.out.println(AuthorId+" "+AuthorName+" "+gender+" "+age+" "+s1+" "+s2);
                for (int j = 0; j < followersId.length; j++) {
                    System.out.print(followersId[j]);
                }
                System.out.println();
                for (int j = 0; j < followingsId.length; j++) {
                    System.out.print(followingsId[j]);
                }
                System.out.println();
//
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
