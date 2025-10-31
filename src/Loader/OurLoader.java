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
        readofusers(csvPaths[0]);
        readofrecipes(csvPaths[1]);
        readofreviews(csvPaths[2]);
    }
    private static void readofusers(String csvPaths) {
        int i = 0;
        boolean flag = false;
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
                int AuthorId = Integer.parseInt(columns[0]);
                String AuthorName = columns[1];
                String gender = columns[2];
                if (((gender.equals("Male"))||(gender.equals("Female")))==false) {
                    continue;
                }
                int age = Integer.parseInt(columns[3]);
                int s1 = Integer.parseInt(columns[4]);
                int s2 = Integer.parseInt(columns[5]);
                String[] followersId = new String[1];
                String[] followingsId = new String[1];
                followersId[0] = "null";
                followingsId[0] = "null";
                String [] columns2 = line.split("\"\"\"");
                if (s1!=0 && s2!=0){
                    try {
                        followersId = columns2[1].split(",");
                        followingsId = columns2[3].split(",");
                    } catch (Exception e){
                        int length = columns2.length;
                        if (length==3){
                            followersId = columns2[1].split(",");
                            followingsId[0] = "null";
                        } else if (length==2){
                            followingsId = columns2[1].split(",");
                            followersId[0] = "null";
                        } else{
                            followersId[0] = "null";
                            followingsId[0] = "null";
                        }
                    }
                } else if (s1==0){
                    followersId[0] = "null";
                    try {
                        followingsId = columns2[3].split(",");
                    }catch (Exception e){
                        followingsId[0] = "null";
                    }
                } else{
                    followingsId[0] = "null";
                    try {
                        followersId = columns2[1].split(",");
                    } catch (Exception e){
                        followersId[0] = "null";
                    }
                }
                /*System.out.println(line);
                for (int j = 0; j < followersId.length; j++) {
                    System.out.print(followersId[j] + " ");
                }
                System.out.println();
                for (int j = 0; j < followingsId.length; j++) {
                    System.out.print(followingsId[j] + " ");
                }
                System.out.println();*/
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
    }
    private static void readofreviews(String csvPaths) {
        int i = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(csvPaths))) {
            i++;
            String line;
            boolean isHeader = true;  // 跳过表头
            String strHolder = "";
            while ((line = br.readLine()) != null) {
                i++;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                String[] columns = line.split(",");
                try {
                    int a =Integer.parseInt(columns[0]);
                } catch (Exception e){
                    if (line.isBlank()==true) continue;
                    line = strHolder+line;
                }
                try {
                    String[] columns2 = line.split("\"\"\"");
                    String[] columns3 = columns2[0].split(",\"");
                    int reviewId = 0;
                    int recipeId = 0;
                    int AuthorId = 0;
                    String AuthorName = "";
                    int Rating = 0;
                    String Review = "";
                    String DateSubmitted = "";
                    String DateModified = "";
                    String[] Likes = new String[1];
                    if (columns3.length == 1) {
                        reviewId = Integer.parseInt(columns[0]);
                        recipeId = Integer.parseInt(columns[1].substring(0, columns[1].length() - 2));
                        AuthorId = Integer.parseInt(columns[2]);
                        AuthorName = columns[3];
                        Rating = Integer.parseInt(columns[4]);
                        Review = columns[5];
                        DateSubmitted = columns[6];
                        DateModified = columns[7];
                    } else {
                        String[] columns33 = columns3[1].split("\",");
                        reviewId = Integer.parseInt(columns[0]);
                        recipeId = Integer.parseInt(columns[1].substring(0, columns[1].length() - 3));
                        AuthorId = Integer.parseInt(columns[2]);
                        AuthorName = columns[3];
                        Rating = Integer.parseInt(columns[4]);
                        Review = columns33[0];
                        String[] columns4 = columns33[1].split(",");
                        DateSubmitted = columns4[0];
                        DateModified = columns4[1];
                    }
                    if (columns2.length>=2) {
                        Likes = columns2[1].split(",");
                    } else{
                        Likes[0] = "null";
                    }
                    strHolder="";
                    /*System.out.println(strHolder.length()+" "+i+" "+line);
                    System.out.println(reviewId+" "+recipeId+" "+AuthorId+" "+AuthorName+" "+Rating+" "+Review+" "+DateSubmitted+" "+DateModified);
                    for (int j = 0;j<Likes.length;j++){
                        System.out.print(Likes[j]+" ");
                    }
                    System.out.println();*/
                } catch (Exception e){
                    strHolder = line;
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
    }
    private static void readofrecipes(String csvPaths) {
        int i = 0;
        int RecipeId = 0;
        String Name = "";
        int AuthorId = 0;
        String AuthorName = "";
        String CookTime = "";
        String PrepTime = "";
        String TotalTime = "";
        String DatePublished = "";
        String Description = "";
        String RecipeCategory = "";
        String[] Keywords = new String[1];
        Keywords[0] = "null";
        String[] Ingredients = new String[1];
        Ingredients[0] = "null";
        float AggregatedRating = 0;
        float ReviewCount = 0;
        float[] Content = new float[9];
        float RecipeServings = 0;
        float RecipeYield = 0;
        String[] RecipeInstructions = new String[1];
        RecipeInstructions[0] = "null";
        String[] FavoriteUsers = new String[1];
        FavoriteUsers[0] = "null";
        try (BufferedReader br = new BufferedReader(new FileReader(csvPaths))) {
            String line;
            String strHolder = "";
            boolean isHeader = true;  // 跳过表头
            while ((line = br.readLine()) != null) {
                i++;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                String[] columns = line.split(",");
                try {
                    int a =Integer.parseInt(columns[0]);
                } catch (Exception e){
                    if (line.isBlank()==true) continue;
                    line = strHolder+line;
                }
                try {
                    String[] columns1 = line.split("\"\"\"");
                    if (columns1.length >= 2) {
                        FavoriteUsers = columns1[1].split(",");
                    } else {
                        FavoriteUsers[0] = "null";
                    }
                    String[] columns2 = columns1[0].split("\"c\\(");
                    String[] columns3 = columns2[0].split("\"\"");
                    if (columns3.length == 1) {
                        String[] columns4 = columns2[0].split(",");
                        RecipeId = Integer.parseInt(columns4[0]);
                        Name = columns4[1];
                        AuthorId = Integer.parseInt(columns4[2]);
                        AuthorName = columns4[3];
                        CookTime = columns4[4];
                        PrepTime = columns4[5];
                        TotalTime = columns4[6];
                        DatePublished = columns4[7];
                        Description = columns4[8];
                        RecipeCategory = columns4[9];
                    } else {
                        String[] columns4 = columns3[0].split(",");
                        RecipeId = Integer.parseInt(columns4[0]);
                        Name = columns4[1];
                        AuthorId = Integer.parseInt(columns4[2]);
                        AuthorName = columns4[3];
                        CookTime = columns4[4];
                        PrepTime = columns4[5];
                        TotalTime = columns4[6];
                        DatePublished = columns4[7];
                        Description = columns3[1];
                        RecipeCategory = columns3[2].substring(1, columns3[2].length() - 1);
                    }
                    String[] c2 = columns2[1].split("\\)\",")[0].split("\"\"");
                    Keywords = new String[(c2.length+1)/2];
                    int point = 0;
                    int j = 1;
                    while (point<Keywords.length) {
                        Keywords[point] = c2[j];
                        point++;
                        j+=2;
                    }
                    String[] columns5 = columns2[2].split("\\)\",");
                    String[] c3 = columns5[0].split("\"\"");
                    Ingredients = new String[(c3.length+1)/2];
                    point = 0;
                    j = 1;
                    while (point<Ingredients.length) {
                        Ingredients[point] = c3[j];
                        point++;
                        j+=2;
                    }
                    String[] columns6 = columns5[1].split(",", -1);
                    AggregatedRating = returnfloat(columns6[0]);
                    ReviewCount = returnfloat(columns6[1]);
                    Content[0] = returnfloat(columns6[2]);
                    Content[1] = returnfloat(columns6[3]);
                    Content[2] = returnfloat(columns6[4]);
                    Content[3] = returnfloat(columns6[5]);
                    Content[4] = returnfloat(columns6[6]);
                    Content[5] = returnfloat(columns6[7]);
                    Content[6] = returnfloat(columns6[8]);
                    Content[7] = returnfloat(columns6[9]);
                    Content[8] = returnfloat(columns6[10]);
                    RecipeServings = returnfloat(columns6[11]);
                    RecipeYield = returnfloat(columns6[12]);

                    String[] c1 = columns2[3].split("\\)\",")[0].split("\"\"");
                    RecipeInstructions = new String[(c1.length+1)/2];
                    point = 0;
                    j = 1;
                    while (point < RecipeInstructions.length) {
                        RecipeInstructions[point] = c1[j];
                        point++;
                        j+=2;
                    }
                    /*System.out.println(line);
                    System.out.println(RecipeId + " " + Name + " " + " " + AuthorId + " " + AuthorName + " " + CookTime + " " + PrepTime + " " + TotalTime + " " + DatePublished);
                    System.out.println(Description);
                    System.out.println(RecipeCategory);
                    for (String s : Keywords) {
                        System.out.println(s);
                    }
                    for (String s : Ingredients) {
                        System.out.println(s);
                    }
                    System.out.println(AggregatedRating + " " + ReviewCount);
                    for (float b : Content) {
                        System.out.println(b);
                    }
                    System.out.println(RecipeServings + " " + RecipeYield);
                    for (String s : RecipeInstructions) {
                        System.out.println(s);
                    }
                    for (String s : FavoriteUsers) {
                        System.out.println(s);
                    }
                    System.out.println();*/
                } catch (Exception e){
                    strHolder = line;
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
    private static float returnfloat(String s){
        if (s.isBlank()==false) {
            return Float.parseFloat(s);
        } else return 0;
    }
}