package Loader;//
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.net.DatagramPacket;
import java.util.*;
import java.sql.*;//
public class OurLoader {
    private static String host = "localhost";
    private static String dbname = "lab";
    private static String user = "postgres";
    private static String pwd = "24680@Wyc";
    private static String port = "5432";
    private static Connection con = null;
    private static PreparedStatement keywords = null;
    private static int keywordscount = 0;
    private static PreparedStatement ingredients = null;
    private static int ingredientscount = 0;
    private static PreparedStatement  nutrition = null;
    private static PreparedStatement descriptions = null;
    private static PreparedStatement  favorite = null;
    private static int favoritecount = 0;
    private static PreparedStatement  times  = null;
    private static PreparedStatement  reviews = null;
    private static int reviewscount = 0;
    private static PreparedStatement  recipes = null;
    private static int recipescount = 0;
    private static PreparedStatement  users = null;
    private static int usercount = 0;
    private static PreparedStatement  likesreviews = null;
    private static int likesreviewscount = 0;
    private static PreparedStatement  followers = null;
    private static int followerscount = 0;
    private static PreparedStatement  followings = null;
    private static int followingcount = 0;
    private static PreparedStatement  instruction = null;
    private static int instructioncount = 0;
    private static int count = 0;
    public static void main(String[] args) {
        long start = System.currentTimeMillis();
        String[] csvPaths = {
                "data/user.csv",
                "data/recipes.csv",
                "data/reviews.csv",
        };
        opendatabase();
        droptables();
        createtablesForLoad();
        SettingSQL();
        long userstart = System.currentTimeMillis();
        readofusers(csvPaths[0]);
        long userend = System.currentTimeMillis();
        System.out.println("导入user文件消耗的时间是"+(userend - userstart)+"ms");
        long recipestart = System.currentTimeMillis();
        readofrecipes(csvPaths[1]);
        long recipesend = System.currentTimeMillis();
        System.out.println("导入recipe文件消耗的时间是"+(recipesend - recipestart)+"ms");
        long reviewstart = System.currentTimeMillis();
        readofreviews(csvPaths[2]);
        long reviewend = System.currentTimeMillis();
        System.out.println("导入review文件消耗的时间是"+(reviewend - reviewstart)+"ms");
        long end = System.currentTimeMillis();
        addConstraintsAndIndexes();
        closedatabase();
        System.out.println("消耗的时间是"+(end - start)+"ms");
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
                boolean flag = false;
                int AuthorId = -1;
                String AuthorName = "";
                String Gender = "";
                int age = -1;
                int f1 = -1;
                int f2 = -1;

                String[] followersId = new String[1];
                followersId[0] = "null";
                String[] followingsId = new String[1];
                followingsId[0] = "null";
                String s = line;
                StringBuilder sb = new StringBuilder(s);
                String[] s1 = sb.toString().split(",",-1);
                AuthorId = Integer.parseInt(s1[0]);
                int cha = 0;
                if (s1[1].contains("\"")) {
                    int index = sb.indexOf(",\"");
                    int index2 = sb.indexOf("\",", index + 2);
                    String substring = sb.substring(index + 2, index2);
                    sb.delete(index, index2 + 1);
                    AuthorName = substring;
                    cha--;
                } else AuthorName = s1[1];
                s1 = sb.toString().split(",",-1);
                Gender = s1[2 + cha];
                age = Integer.parseInt(s1[3 + cha]);
                f1 = Integer.parseInt(s1[4 + cha]);
                f2 = Integer.parseInt(s1[5 + cha]);
                if (s1[6 + cha].contains("\"\"\"")) {
                    int index = sb.indexOf(",\"\"\"");
                    int index2 = sb.indexOf("\"\"\",", index + 4);
                    String substring = sb.substring(index + 4, index2);
                    sb.delete(index, index2 + 3);
                    followersId = substring.split(",");
                    cha--;
                } else {
                    f1 = 0;
                }
                s1 = sb.toString().split(",",-1);
                if (s1[7 + cha].contains("\"\"\"")) {
                    int index = sb.indexOf(",\"\"\"");
                    int index2 = sb.indexOf("\"\"\"", index + 4);
                    String substring = sb.substring(index + 4, index2);
                    sb.delete(index, index2 + 2);
                    followingsId = substring.split(",");
                    cha--;
                } else {
                    f2 = 0;
                }
                userSQL(AuthorId,AuthorName,Gender,age,f1,f2,followersId,followingsId);
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
        try {
            users.executeBatch();
            followings.executeBatch();
            followers.executeBatch();
            con.commit();
            users.clearBatch();
            followings.clearBatch();
            followers.clearBatch();
        } catch (SQLException e) {
            giveException(e);
        }
    }

    private static void readofreviews(String csvPaths) {
        int i = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(csvPaths))) {
            i++;
            String line;
            String nextline = br.readLine();
            boolean isHeader = true;  // 跳过表头
            String strHolder = "";
            int lastReviewId = -1;
            while (true) {
                int reviewId = -1;
                int recipeId = -1;
                int AuthorId = -1;
                String AuthorName = "";
                int Rating = -1;
                String Review = "";
                String DateSubmitted = "";
                String DateModified = "";
                String[] Likes = new String[1];
                Likes[0] ="null";
                line = nextline;
                nextline = br.readLine();
                if (line==null) break;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                if (nextline!=null){
                    String text = nextline.split(",")[0];
                    if ((!text.matches("\\d+"))) {
                        strHolder = strHolder+line;
                        continue;
                    }
                    if (lastReviewId-Integer.parseInt(text)>10||Integer.parseInt(text)-lastReviewId>10) {
                        strHolder = strHolder+line;
                        continue;
                    }
                }
                String text2 = line.split(",")[0];
                if (text2==null||text2.isBlank()||(!text2.matches("\\d"))) {
                    line = strHolder + line;
                }
                try {
                    i++;
                    strHolder = "";
                    String s = line;
                    if (s.substring(s.length()-3).equals("\"\"\"")){
                        int index0 = s.lastIndexOf(",\"\"\"");
                        String substring = s.substring(index0+4,s.length()-3);
                        Likes = substring.split(",");
                    }
                    StringBuilder sb = new StringBuilder(s);
                    String[] s1 = sb.toString().split(",");
                    reviewId = Integer.parseInt(s1[0]);
                    recipeId = returnInt(s1[1]);
                    AuthorId = Integer.parseInt(s1[2]);
                    int cha = 0;
                    if (s1[3].contains("\"")){
                        int index = sb.indexOf(",\"");
                        int index2 = sb.indexOf("\",",index+2);
                        String substring = sb.substring(index+2,index2);
                        sb.delete(index,index2+1);
                        AuthorName = substring;
                        cha--;
                    } else AuthorName = s1[3];
                    s1 = sb.toString().split(",");
                    Rating = Integer.parseInt(s1[4+cha]);
                    if (s1[5+cha].contains("\"")){
                        int index = sb.indexOf(",\"");
                        int index2 = sb.indexOf("\",",index+2);
                        String substring = sb.substring(index+2,index2);
                        sb.delete(index,index2+1);
                        Review = substring;
                        cha--;
                    } else Review = s1[5+cha];
                    s1 = sb.toString().split(",");
                    DateSubmitted = s1[6+cha];
                    DateModified = s1[7+cha];
                    lastReviewId = reviewId;
                    reviewSQL(reviewId,recipeId,AuthorId,AuthorName,Rating,Review,DateSubmitted,DateModified,Likes);
                } catch (Exception e){
                    System.out.println("未知错误？？？？？？？");
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
        try {
             reviews.executeBatch();
             likesreviews.executeBatch();
             con.commit();
             reviews.clearBatch();
             likesreviews.clearBatch();
        }catch (SQLException e){
            giveException(e);
        }
    }
    private static void readofrecipes(String csvPaths) {
        try (BufferedReader br = new BufferedReader(new FileReader(csvPaths))) {
            String line;
            String nextline = br.readLine();
            String strHolder = "";
            boolean isHeader = true;  // 跳过表头
            int lastRecipeId = -1;
            while (true) {
                int i = 0;
                int RecipeId = -1;
                String Name = "";
                int AuthorId = -1;
                String AuthorName = "";
                String CookTime = "";
                String PrepTime = "";
                String TotalTime = "";
                String DatePublished = "";
                String Description = "";
                String RecipeCategory = "";
                float AggregatedRating = -1;
                int ReviewCount = -1;
                float[] Content = new float[9];
                for (int j = 0;j<9;j++){
                    Content[j] = -1;
                }
                int RecipeServings = -1;
                float RecipeYield = -1;
                String[] Keywords = new String[1];
                Keywords[0] = "null";
                String[] Ingredients = new String[1];
                Ingredients[0] = "null";
                String[] RecipeInstructions = new String[1];
                RecipeInstructions[0] = "null";
                String[] FavoriteUsers = new String[1];
                FavoriteUsers[0] = "null";
                line = nextline;
                nextline = br.readLine();
                if (line==null) break;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                if (nextline!=null){
                   String text = nextline.split(",")[0];
                   if ((!text.matches("\\d+"))) {
                       strHolder = strHolder+line;
                       continue;
                   }
                   if ((lastRecipeId-Integer.parseInt(text))>5 || (Integer.parseInt(text)-lastRecipeId)>5) {
                       strHolder = strHolder+line;
                       continue;
                   }
                }
                String text2 = line.split(",")[0];
                if (text2==null||text2.isBlank()||(!text2.matches("\\d"))){
                    line = strHolder+line;
                }
                try {
                    i++;
                    strHolder = "";
                    String s = line;
                    if (s.substring(s.length()-3).equals("\"\"\"")){
                        int index0 = s.lastIndexOf(",\"\"\"");
                        String substring = s.substring(index0+4,s.length()-3);
                        FavoriteUsers = substring.split(",");
                    }
                    StringBuilder sb = new StringBuilder(s);
                    String[] s1 = s.split(",");
                    int cha1 = 0;
                    int cha2 = 0;
                    int cha3 = 0;
                    int cha4 = 0;
                    RecipeId = Integer.parseInt(s1[0]);
                    if (s1[1].contains("\"")){
                        int index = sb.indexOf(",\"");
                        int index2 = sb.indexOf("\",",index+2);
                        String substring = sb.substring(index+2,index2);
                        sb.delete(index,index2+1);
                        Name = substring;
                        cha1 = -1;
                    } else Name = s1[1];
                    s1 = sb.toString().split(",");
                    AuthorId = Integer.parseInt(s1[2+cha1]);
                    AuthorName = s1[3+cha1];
                    CookTime = s1[4+cha1];
                    PrepTime = s1[5+cha1];
                    TotalTime = s1[6+cha1];
                    if (CookTime.isEmpty()&&!PrepTime.isEmpty()&&!TotalTime.isEmpty()){
                        CookTime = subtract(PrepTime,TotalTime);
                    }
                    DatePublished =s1[7+cha1];
                    if (s1[8+cha1].contains("\"")){
                        int index = sb.indexOf(",\"");
                        int index2 = sb.indexOf("\",",index+2);
                        String substring = sb.substring(index+2,index2);
                        sb.delete(index,index2+1);
                        Description = substring;
                        cha2 = -1;
                    } else Description = s1[8+cha1];
                    s1 = sb.toString().split(",");
                    RecipeCategory = s1[9+cha1+cha2];
                    //System.out.println(RecipeId+" "+Name+" "+AutherId+" "+AutherName+" "+CookTime+" "+PrepTime+" "+TotalTime+" "+ DatePublished +" "+Description+" "+RecipeCategory);

                    if (s1[10 + cha1 + cha2].contains("\"c(")) {
                        int index = sb.indexOf(",\"c(");
                        int index2 = sb.indexOf(")\",",index+3);
                        String substring = sb.substring(index + 4, index2);
                        sb.delete(index , index2 + 2);
                        Keywords =  gouzao(Keywords,substring);
                        cha3 = -1;
                    } else if (s1[10 + cha1 + cha2].contains("\"\"\"")) {
                        int index = sb.indexOf(",\"\"\"");
                        int index2 = sb.indexOf("\"\"\",",index+4);
                        String substring = sb.substring(index + 4, index2);
                        sb.delete(index , index2 + 3);
                        Keywords =  gouzao(Keywords,substring);
                        cha3 = -1;
                    }
                    s1 = sb.toString().split(",");
                    if (s1[11 + cha1 + cha2+cha3].contains("\"c(")) {
                        int index = sb.indexOf(",\"c(");
                        int index2 = sb.indexOf(")\",",index+3);
                        String substring = sb.substring(index + 4, index2);
                        sb.delete(index , index2 + 2);
                        Ingredients = gouzao(Ingredients,substring);
                        cha4 = -1;
                    } else if (s1[11 + cha1 + cha2+cha3].contains("\"\"\"")) {
                        int index = sb.indexOf(",\"\"\"");
                        int index2 = sb.indexOf("\"\"\",",index+4);
                        String substring = sb.substring(index + 4, index2);
                        sb.delete(index , index2 + 3);
                        Ingredients = gouzao(Ingredients,substring);
                        cha4 = -1;
                    }
                    int cha = cha1+cha2+cha3+cha4;
                    s1 = sb.toString().split(",",-1);
                    AggregatedRating = returnfloat(s1[12+cha]);
                    ReviewCount = returnInt(s1[13+cha]);
                    Content[0] = returnfloat(s1[14+cha]);
                    Content[1] = returnfloat(s1[15+cha]);
                    Content[2] = returnfloat(s1[16+cha]);
                    Content[3] = returnfloat(s1[17+cha]);
                    Content[4] = returnfloat(s1[18+cha]);
                    Content[5] = returnfloat(s1[19+cha]);
                    Content[6] = returnfloat(s1[20+cha]);
                    Content[7] = returnfloat(s1[21+cha]);
                    Content[8] = returnfloat(s1[22+cha]);
                    RecipeServings = returnInt(s1[23+cha]);
                    RecipeYield = returnfloat(s1[24+cha]);
                    if (s1[25+cha].contains("\"c(")) {
                        int index = sb.indexOf(",\"c(");
                        int index2 = sb.indexOf(")\",",index+3);
                        String substring = sb.substring(index + 4, index2);
                        sb.delete(index , index2 +2);
                        RecipeInstructions = gouzao(RecipeInstructions,substring);
                    } else if (s1[25+cha].contains("\"\"\"")) {
                        int index = sb.indexOf(",\"\"\"");
                        int index2 = sb.indexOf("\"\"\",",index+4);
                        String substring = sb.substring(index + 4, index2);
                        sb.delete(index , index2 + 3);
                        RecipeInstructions = gouzao(RecipeInstructions,substring);
                    }
                    lastRecipeId = RecipeId;
                    recipeSQL(RecipeId,Name,AuthorId,AuthorName,CookTime,PrepTime,TotalTime,DatePublished,Description, RecipeCategory,AggregatedRating,ReviewCount,Content,RecipeServings,RecipeYield,Keywords,Ingredients, RecipeInstructions,FavoriteUsers);
                } catch (Exception e){
                    System.out.println(line);
                    System.out.println(e);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
        try {
            recipes.executeBatch();
            nutrition.executeBatch();
            descriptions.executeBatch();
            times.executeBatch();
            keywords.executeBatch();
            ingredients.executeBatch();
            instruction.executeBatch();
            favorite.executeBatch();
            con.commit();
            recipes.clearBatch();
            nutrition.clearBatch();
            descriptions.clearBatch();
            times.clearBatch();
            keywords.clearBatch();
            ingredients.clearBatch();
            instruction.clearBatch();
            favorite.clearBatch();
        } catch (SQLException e){
            giveException(e);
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
    private static void closedatabase(){
        if (con != null) {
            try {
                if (keywords != null) {keywords.close();}
                if (ingredients != null) {ingredients.close();}
                if (nutrition != null) {nutrition.close();}
                if (descriptions != null) {descriptions.close();}
                if (favorite != null) {favorite.close();}
                if (times!=null) {times.close();}
                if (reviews != null) {reviews.close();}
                if (recipes != null) {recipes.close();}
                if (users!=null) {users.close();}
                if (followers != null) {followers.close();}
                if (followings != null) {followings.close();}
                if (likesreviews != null) {likesreviews.close();}
                if (instruction!=null){instruction.close();}
                con.close();
                con = null;
            } catch (Exception e) {
                System.out.println("关闭数据库遇到错误");
                System.out.println(e.getMessage());
            }
        }
    }
    private static int returnInt(String s){
        if (s.isEmpty()==false) {
            try {
                int f = Integer.parseInt(s.substring(0,s.length()-2));
                return f;
            } catch (NumberFormatException e) {
                return -1;
            }
        } else return -1;
    }
    private static float returnfloat(String s){
        if (s.isEmpty()==false) {
            try {
                float f = Float.parseFloat(s);
                return f;
            } catch (NumberFormatException e) {
                return -1;
            }
        } else return -1;
    }
    private static void giveException(SQLException e){
        System.out.println("批处理添加数据时出错"+e.getMessage());
        SQLException next = e.getNextException();
        while (next != null) {
            System.out.println("下一个异常: " + next.getMessage());
            next = next.getNextException();
        }
        e.printStackTrace();
        System.out.println(count);
        System.exit(1);
    }
    private static void SettingSQL(){
        try {
            String sql = "insert into USERS(AuthorId, AuthorName, Gender, Age, Followers, Following) values (?,?,?,?,?,?);";
            users = con.prepareStatement(sql);
            String sql2 = "insert into USER_FOllOWING(AuthorId, FollowingId) values(?,?);";
            followings = con.prepareStatement(sql2);
            String sql3 = "insert into USER_FOLLOWERS(Authorid, followerid) values (?,?);";
            followers = con.prepareStatement(sql3);
            String sql4 = "insert into RECIPES(RecipeId, Name, AuthorId) values (?,?,?);";
            recipes = con.prepareStatement(sql4);
            String sql5 = "insert into RECIPE_FAVORITE(RecipeId, FavoriteUsers) values(?,?);";
            favorite = con.prepareStatement(sql5);
            String sql6 = "insert into RECIPE_KEYWORDS(RecipeId, KeyWord,Sequence) values (?,?,?);";
            keywords = con.prepareStatement(sql6);
            String sql7 = "insert into RECIPE_INGREDIENTS(RecipeId, IngredientPart,Sequence) values (?,?,?);";
            ingredients = con.prepareStatement(sql7);
            String sql8 = "insert into RECIPE_NUTRITION(RecipeId, Calories, FatContent, SaturatedFatContent, CholesterolContent, SodiumContent, CarbohydrateContent, FiberContent, SugarContent, ProteinContent) values(?,?,?,?,?,?,?,?,?,?);";
            nutrition = con.prepareStatement(sql8);
            String sql9 = "insert into RECIPE_DESCRIPTIONS(RecipeId, Description, RecipeServings, RecipeYields, RecipeCategory, DataPublished, AggregatedRating, ReviewCount) values (?,?,?,?,?,?,?,?);";
            descriptions = con.prepareStatement(sql9);
            String sql10 = "insert into RECIPE_INSTRUCTIONS(recipeid, step, recipeinstrutions) values (?,?,?);";
            instruction = con.prepareStatement(sql10);
            String sql11 = "insert into RECIPE_TIMES(RecipeId, CookTime, PrepTime, TotalTime) values(?,?,?,?);";
            times = con.prepareStatement(sql11);
            String sql12 = "insert into REVIEWS(ReviewId, RecipeId, AuthorId, Rating, Review, DataSubmitted, DataModified)  values (?,?,?,?,?,?,?);";
            reviews = con.prepareStatement(sql12);
            String sql13 = "insert into USER_LIKES_REVIEWS(ReviewId, LikeReviewAuthor) values (?,?);";
            likesreviews = con.prepareStatement(sql13);
        } catch (Exception e){
            System.out.println("there is something when create sql statement");
        }
    }
    private static void reviewSQL(int ReviewId,int RecipeId,int AuthorId,String AuthorName,int Rating,String Review,String DataSubmitted,String DataModified,String[] Likes){
            fillreviews(ReviewId,RecipeId,AuthorId,AuthorName,Rating,Review,DataSubmitted,DataModified);
            filllikes(ReviewId,Likes);
            try {
                if (reviewscount>=1000){
                    reviews.executeBatch();
                    con.commit();
                    reviews.clearBatch();
                    if (likesreviewscount>=5000){
                        likesreviews.executeBatch();
                        con.commit();
                        likesreviews.clearBatch();
                        likesreviewscount = 0;
                    }
                    reviewscount = 0;
                }
            } catch (SQLException e){
                giveException(e);
            }
    }
    private static void recipeSQL(int RecipeId,String Name,int AuthorId,String AuthorName,String CookTime,String PrepTime,String TotalTime,String DatePublished,
                                  String Description,String RecipeCategory,float AggregatedRating,int ReviewCount,float[]Content,int RecipeServings,float RecipeYield,
                                  String[] Keywords,String[] Ingredients,String[] RecipeInstructions,String[] FavoriteUsers) {
        fillrecipes(RecipeId,Name,AuthorId,AuthorName);
        fillfavorite(RecipeId,FavoriteUsers);
        fillkeywords(RecipeId,Keywords);
        fillingredients(RecipeId,Ingredients);
        fillnutrition(RecipeId,Content);
        filldescription(RecipeId,Description,RecipeServings,RecipeYield,RecipeCategory,DatePublished,AggregatedRating,ReviewCount);
        fillinstructions(RecipeId,RecipeInstructions);
        filltimes(RecipeId,CookTime,PrepTime,TotalTime);
        try {
            if (recipescount >= 1000) {
                recipes.executeBatch();
                nutrition.executeBatch();
                descriptions.executeBatch();
                times.executeBatch();
                con.commit();
                recipes.clearBatch();
                nutrition.clearBatch();
                descriptions.clearBatch();
                times.clearBatch();
                if (favoritecount>=5000){
                    favorite.executeBatch();
                    con.commit();
                    favorite.clearBatch();
                    favoritecount = 0;
                }
                if (keywordscount >= 5000) {
                    keywords.executeBatch();
                    con.commit();
                    keywords.clearBatch();
                    keywordscount = 0;
                }
                if (ingredientscount >= 5000) {
                    ingredients.executeBatch();
                    con.commit();
                    ingredients.clearBatch();
                    ingredientscount = 0;
                }
                if (instructioncount >= 5000) {
                    instruction.executeBatch();
                    con.commit();
                    instruction.clearBatch();
                    instructioncount = 0;
                }
                recipescount=0;
            }
        } catch (SQLException ex) {
            giveException(ex);
        }
    }
    private static void userSQL(int AuthorId,String AuthorName,String Gender,int age,int s1,int s2,String[]followersId,String[]followingsId){
        fillusers(AuthorId,AuthorName,Gender,age,s1,s2);
        fillfollowers(AuthorId,followersId);
        fillfollowings(AuthorId,followingsId);
        if (usercount>=1000){
            try {
                users.executeBatch();
                users.clearBatch();
            } catch (SQLException e){
                giveException(e);
            }
            usercount=0;
            if (followingcount>=5000){
                try {
                    followings.executeBatch();
                    followings.clearBatch();
                } catch (SQLException e){
                    giveException(e);
                }
                followingcount=0;
            }
            if (followerscount>=5000){
                try{
                    followers.executeBatch();
                    followers.clearBatch();
                }catch (SQLException e){
                    giveException(e);
                }
                followerscount=0;
            }
        }
    }
    private static String[] gouzao(String[] s1,String substring){
        if (substring.indexOf("\"\", \"\"")<0) {
            s1 = new String[1];
            s1[0] = substring;
        } else {
            s1 = substring.split("\"\", \"\"");
            s1[0] = s1[0].substring(2, s1[0].length());
            s1[s1.length - 1] = s1[s1.length - 1].substring(0, s1[s1.length - 1].length() - 2);
        }
        return s1;
    }
    private static void fillreviews(int ReviewId,int RecipeId,int AuthorId,String AuthorName,int Rating,String Review,String DataSubmitted,String DataModified){
        try {
            if (ReviewId!=-1){
                reviewscount++;
                reviews.setInt(1,ReviewId);
                if (RecipeId!=-1) reviews.setInt(2,RecipeId);else reviews.setNull(2,Types.INTEGER);
                if (AuthorId!=-1) reviews.setInt(3,AuthorId);else reviews.setNull(3,Types.INTEGER);
                if (Rating!=-1) reviews.setInt(4,Rating);else reviews.setNull(5,Types.INTEGER);
                if (!Review.isEmpty()) reviews.setString(5,Review);else reviews.setNull(6,Types.VARCHAR);
                if (!DataSubmitted.isEmpty()) reviews.setString(6,DataSubmitted);else reviews.setNull(7,Types.VARCHAR);
                if (!DataModified.isEmpty()) reviews.setString(7,DataModified);else reviews.setNull(8,Types.VARCHAR);
                reviews.addBatch();
            }
        } catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void filllikes(int ReviewId,String[] Likes){
        try {
            for (String s :Likes){
                if (s.equals("null")) continue;
                likesreviewscount++;
                likesreviews.setInt(1,ReviewId);
                likesreviews.setInt(2,Integer.parseInt(s));
                likesreviews.addBatch();
            }
        }catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void fillrecipes(int RecipeId,String name,int AuthorId,String AuthorName){
        try{
            if (RecipeId!=-1) {
                recipescount++;
                recipes.setInt(1, RecipeId);
                if (!name.isEmpty())recipes.setString(2, name);else recipes.setNull(2, Types.VARCHAR);
                if (AuthorId!=-1)recipes.setInt(3, AuthorId);else recipes.setNull(3, Types.INTEGER);
                recipes.addBatch();
            }
        }catch (Exception e){
            System.out.println("there is something when put the data into the database1");
        }
    }
    private static void fillfavorite(int RecipeId,String[] favorites){
        try{
            for (String s: favorites){
                if (s.equals("null")==true) continue;
                favoritecount++;
                favorite.setInt(1,RecipeId);
                favorite.setInt(2,Integer.parseInt(s));
                favorite.addBatch();
            }
        } catch (SQLException e){
            System.out.println("there is something when put the data into the database2");
            System.out.println(e.getMessage());
        }
    }
    private static void fillkeywords(int RecipeId,String[] Keywords){
        int i = 0;
        try{
            for (String s: Keywords){
                if (s.equals("null")==true) continue;
                i++;
                keywordscount++;
                keywords.setInt(1,RecipeId);
                keywords.setString(2,s);
                keywords.setInt(3,i);
                keywords.addBatch();
            }
        } catch (Exception e){
            System.out.println("there is something when put the data into the database3");
        }
    }
    private static void fillingredients(int RecipeId,String[] Ingredients){
        int i = 0;
        try{
            for (String s: Ingredients){
                if (s.equals("null")==true) continue;
                i++;
                ingredientscount++;
                ingredients.setInt(1,RecipeId);
                ingredients.setString(2,s);
                ingredients.setInt(3,i);
                ingredients.addBatch();
            }
        } catch (Exception e){
            System.out.println("there is something when put the data into the database4");
        }
    }
    private static void fillnutrition(int RecipeId,float[] contents){
        try {
            nutrition.setInt(1,RecipeId);
            if (contents[0]!=-1)nutrition.setFloat(2,contents[0]); else nutrition.setNull(2,Types.FLOAT);
            if (contents[1]!=-1)nutrition.setFloat(3,contents[1]); else nutrition.setNull(3,Types.FLOAT);
            if (contents[2]!=-1)nutrition.setFloat(4,contents[2]); else nutrition.setNull(4,Types.FLOAT);
            if (contents[3]!=-1)nutrition.setFloat(5,contents[3]); else nutrition.setNull(5,Types.FLOAT);
            if (contents[4]!=-1)nutrition.setFloat(6,contents[4]); else nutrition.setNull(6,Types.FLOAT);
            if (contents[5]!=-1)nutrition.setFloat(7,contents[5]); else nutrition.setNull(7,Types.FLOAT);
            if (contents[6]!=-1)nutrition.setFloat(8,contents[6]); else nutrition.setNull(8,Types.FLOAT);
            if (contents[7]!=-1)nutrition.setFloat(9,contents[7]); else nutrition.setNull(9,Types.FLOAT);
            if (contents[8]!=-1)nutrition.setFloat(10,contents[8]); else nutrition.setNull(10,Types.FLOAT);
            nutrition.addBatch();
        } catch (Exception e){
            System.out.println("there is something when put the data into the database5");
        }
    }
    private static void filldescription(int RecipeId,String description,int RecipeServings,float RecipeYield,String RecipeCategory,String DatePublished,float AggregatedRating,int ReviewCount){
        try {
            descriptions.setInt(1,RecipeId);
            if (!description.isEmpty())descriptions.setString(2,description); else descriptions.setNull(2,Types.VARCHAR);
            if (RecipeServings!=-1)descriptions.setInt(3,RecipeServings); else descriptions.setNull(3,Types.INTEGER);
            if (RecipeYield!=-1)descriptions.setFloat(4,RecipeYield); else descriptions.setNull(4,Types.FLOAT);
            if (!RecipeCategory.isEmpty())descriptions.setString(5,RecipeCategory);else descriptions.setNull(5,Types.VARCHAR);
            if (!DatePublished.isEmpty())descriptions.setString(6,DatePublished);else descriptions.setNull(6,Types.VARCHAR);
            if (AggregatedRating!=-1)descriptions.setFloat(7,AggregatedRating); else descriptions.setNull(7,Types.FLOAT);
            if (ReviewCount!=-1)descriptions.setInt(8,ReviewCount); else descriptions.setNull(8,Types.INTEGER);
            descriptions.addBatch();
        } catch (Exception e){
            System.out.println("there is something when put the data into the database6");
        }
    }
    private static void fillinstructions(int RecipeId,String[] instructions){
        int i = 0;
        try{
            for (String s: instructions){
                if (s.equals("null")==true) continue;
                i++;
                instructioncount++;
                instruction.setInt(1,RecipeId);
                instruction.setInt(2,i);
                instruction.setString(3,s);
                instruction.addBatch();
            }
        } catch (Exception e){
            System.out.println("there is something when put the data into the database7");
        }
    }
    private static void filltimes(int RecipeId,String cooktime,String preptime,String totaltime){
        try {
            times.setInt(1,RecipeId);
            if (!cooktime.isEmpty())times.setString(2,cooktime); else times.setNull(2,Types.VARCHAR);
            if (!preptime.isEmpty())times.setString(3,preptime); else times.setNull(3,Types.VARCHAR);
            if (!totaltime.isEmpty())times.setString(4,totaltime); else times.setNull(4,Types.VARCHAR);
            times.addBatch();
        }catch (Exception e){
            System.out.println("there is something when put the data into the database8");
        }
    }
    private static void fillusers(int AuthorId,String AuthorName,String gender,int age,int s1,int s2){
        try {
            if (AuthorId!=-1) {
                usercount++;
                users.setInt(1, AuthorId);
                if (!AuthorName.isEmpty())users.setString(2, AuthorName); else users.setNull(2,java.sql.Types.VARCHAR);
                if (!gender.isEmpty())users.setString(3, gender);else users.setNull(3,java.sql.Types.VARCHAR);
                if (age!=-1)users.setInt(4, age);else users.setNull(4,java.sql.Types.INTEGER);
                if (s1!=-1)users.setInt(5, s1);else users.setNull(5,java.sql.Types.INTEGER);
                if (s2!=-1)users.setInt(6, s2);else users.setNull(6,java.sql.Types.INTEGER);
                users.addBatch();
            }
        } catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void fillfollowings(int AuthorId,String[] FolliowingsId){
        for (String s :FolliowingsId){
            followingcount++;
            try{
                if ("null".equals(s)){
                    continue;
                } else{
                    followings.setInt(1,AuthorId);
                    followings.setInt(2,Integer.parseInt(s));
                    followings.addBatch();
                }
            } catch (Exception e){
                System.out.println("there is something when put the data into the database");
            }
        }
    }
    private static void fillfollowers(int AuthorId,String[] FollowersId){
        for (String s :FollowersId){
            followerscount++;
            try {
                if ("null".equals(s)){
                    continue;
                } else{
                    followers.setInt(1,AuthorId);
                    followers.setInt(2,Integer.parseInt(s));
                    followers.addBatch();
                }
            } catch (Exception e){
                System.out.println("there is something when put the data into the database");
            }
        }
    }
    private static void createtables(){
        String sql1 = "create table USERS(\n" +
                "    AuthorId integer primary key,\n" +
                "    AuthorName varchar  ,\n" +
                "    Gender varchar ,\n" +
                "    Age integer check(Age>=0),\n" +
                "    Followers integer,\n" +
                "    Following integer\n" +
                ");";
        String sql2 = "create table USER_FOllOWING(\n" +
                "    AuthorId integer  ,\n" +
                "    FollowingId integer  ,\n" +
                "    foreign key (AuthorId) references USERS(AuthorId) deferrable initially deferred,\n" +
                "    foreign key (FollowingId) references USERS(AuthorId) deferrable initially deferred,\n" +
                "    primary key (AuthorId,FollowingId)\n" +
                ");";
        String sql3 = "create table USER_FOLLOWERS(\n" +
                "    AuthorId integer  ,\n" +
                "    FollowerId integer  ,\n" +
                "    foreign key (AuthorId) references USERS(AuthorId) deferrable initially deferred,\n" +
                "    foreign key (FollowerId) references USERS(AuthorId) deferrable initially deferred,\n" +
                "    primary key (AuthorId,FollowerId)\n" +
                ");";
        String sql4 = "create table RECIPES (\n" +
                "    RecipeId integer primary key ,\n" +
                "    Name varchar  ,\n" +
                "    AuthorId integer ,\n" +
                "    foreign key (AuthorId) references USERS(AuthorId)\n" +
                ");";
        String sql5 = "create table RECIPE_FAVORITE(\n" +
                "    RecipeId integer ,\n" +
                "    FavoriteUsers integer,\n" +
                "    foreign key (RecipeId) references RECIPES(RecipeId),\n" +
                "    foreign key (FavoriteUsers) references USERS(AuthorId),\n" +
                "    primary key (RecipeId,FavoriteUsers)\n" +
                ");";
        String sql6 = "create table RECIPE_KEYWORDS(\n" +
                "    RecipeId integer  ,\n" +
                "    KeyWord varchar  ,\n" +
                "    Sequence integer ,\n" +
                "    foreign key (RecipeId) references RECIPES(RecipeId),\n" +
                "    primary key (RecipeId,Sequence)\n" +
                ");";
        String sql7 = "create table RECIPE_INGREDIENTS(\n" +
                "    RecipeId integer ,\n" +
                "    IngredientPart varchar ,\n" +
                "    Sequence integer,\n" +
                "    foreign key (RecipeId) references RECIPES(RecipeId),\n" +
                "    primary key (RecipeId,Sequence)\n" +
                ");";
        String sql8 = "create table RECIPE_NUTRITION(\n" +
                "    RecipeId integer primary key ,\n" +
                "    Calories numeric  ,\n" +
                "    FatContent numeric  ,\n" +
                "    SaturatedFatContent numeric ,\n" +
                "    CholesterolContent numeric  ,\n" +
                "    SodiumContent numeric  ,\n" +
                "    CarbohydrateContent numeric  ,\n" +
                "    FiberContent numeric  ,\n" +
                "    SugarContent numeric  ,\n" +
                "    ProteinContent numeric  ,\n" +
                "    foreign key (RecipeId) references RECIPES(RecipeId)\n" +
                ");";
        String sql9 = "create table RECIPE_DESCRIPTIONS(\n" +
                "    RecipeId integer primary key ,\n" +
                "    Description varchar ,\n" +
                "    RecipeServings integer  ,\n" +
                "    RecipeYields numeric  ,\n" +
                "    RecipeCategory varchar  ,\n" +
                "    DataPublished varchar  ,\n" +
                "    AggregatedRating numeric ,\n" +
                "    ReviewCount numeric ,\n" +
                "    foreign key (RecipeId) references RECIPES(RecipeId)\n" +
                ");";
        String sql10 = "create table RECIPE_INSTRUCTIONS(\n" +
                "    RecipeId integer ,\n" +
                "    Step integer,\n" +
                "    RecipeInstrutions varchar  ,\n" +
                "    foreign key (RecipeId) references RECIPES(RecipeId),\n" +
                "    primary key (RecipeId,Step)\n" +
                ");";
        String sql11 = "create table RECIPE_TIMES(\n" +
                "    RecipeId integer ,\n" +
                "    CookTime varchar  ,\n" +
                "    PrepTime varchar  ,\n" +
                "    TotalTime varchar  ,\n" +
                "    foreign key (RecipeId) references RECIPES(RecipeId)  ,\n" +
                "primary key (RecipeId,TotalTime)\n" +
                ");";
        String sql12 = "create table REVIEWS(\n" +
                "    ReviewId integer primary key ,\n" +
                "    RecipeId integer ,\n" +
                "    AuthorId integer ,\n" +
                "    Rating numeric  ,\n" +
                "    Review varchar ,\n" +
                "    DataSubmitted varchar  ,\n" +
                "    DataModified varchar  ,\n" +
                "    foreign key (RecipeId) references RECIPES(RecipeId),\n" +
                "    foreign key (AuthorId) references USERS(AuthorId)\n" +
                ");";
        String sql13 = "create table USER_LIKES_REVIEWS(\n" +
                "    ReviewId integer ,\n" +
                "    LikeReviewAuthor integer ,\n" +
                "    foreign key (ReviewId) references REVIEWS(ReviewId) deferrable initially deferred,\n" +
                "    foreign key (LikeReviewAuthor) references  USERS(AuthorId),\n" +
                "    primary key (ReviewId,LikeReviewAuthor)\n" +
                ");";
        try {
            Statement stmt = con.createStatement();
            stmt.executeUpdate(sql1);
            stmt.executeUpdate(sql2);
            stmt.executeUpdate(sql3);
            stmt.executeUpdate(sql4);
            stmt.executeUpdate(sql5);
            stmt.executeUpdate(sql6);
            stmt.executeUpdate(sql7);
            stmt.executeUpdate(sql8);
            stmt.executeUpdate(sql9);
            stmt.executeUpdate(sql10);
            stmt.executeUpdate(sql11);
            stmt.executeUpdate(sql12);
            stmt.executeUpdate(sql13);
            con.commit();
        } catch (Exception e){
            System.out.println("create表格时失败");
        }
    }
    private static void droptables(){
        String sql1 = "DROP TABLE IF EXISTS recipe_keywords      CASCADE;";
        String sql2 = "DROP TABLE IF EXISTS recipe_ingredients   CASCADE;";
        String sql3 = "DROP TABLE IF EXISTS recipe_nutrition     CASCADE;";
        String sql4 = "DROP TABLE IF EXISTS recipe_descriptions  CASCADE;";
        String sql5 = "DROP TABLE IF EXISTS recipe_favorite      CASCADE;";
        String sql6 = "DROP TABLE IF EXISTS recipe_times         CASCADE;";
        String sql7 = "DROP TABLE IF EXISTS reviews              CASCADE;";
        String sql8 = "DROP TABLE IF EXISTS recipes              CASCADE;";
        String sql9 = "DROP TABLE IF EXISTS users                CASCADE;";
        String sql10 = "DROP TABLE IF EXISTS user_likes_reviews  CASCADE;";
        String sql11 = "DROP TABLE IF EXISTS user_followers      CASCADE;";
        String sql12 = "DROP TABLE IF EXISTS user_following      CASCADE;";
        String sql13 = "DROP TABLE IF EXISTS recipe_instructions CASCADE;";
        try {
            Statement stmt = con.createStatement();
            stmt.executeUpdate(sql1);
            stmt.executeUpdate(sql2);
            stmt.executeUpdate(sql3);
            stmt.executeUpdate(sql4);
            stmt.executeUpdate(sql5);
            stmt.executeUpdate(sql6);
            stmt.executeUpdate(sql7);
            stmt.executeUpdate(sql8);
            stmt.executeUpdate(sql9);
            stmt.executeUpdate(sql10);
            stmt.executeUpdate(sql11);
            stmt.executeUpdate(sql12);
            stmt.executeUpdate(sql13);
            con.commit();
        } catch (Exception e){
            System.out.println("drop表格时失败");
        }
    }private static void addConstraintsAndIndexes() {
        opendatabase();
        try (Statement stmt = con.createStatement()) {
            stmt.executeUpdate(
                    "ALTER TABLE users " +
                            "ADD CONSTRAINT users_pkey PRIMARY KEY (authorid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE users " +
                            "ADD CONSTRAINT users_age_nonneg CHECK (age >= 0);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE user_following " +
                            "ADD CONSTRAINT user_following_pkey PRIMARY KEY (authorid, followingid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE user_following " +
                            "ADD CONSTRAINT user_following_author_fk " +
                            "FOREIGN KEY (authorid) REFERENCES users(authorid) " +
                            "DEFERRABLE INITIALLY DEFERRED;"
            );
            stmt.executeUpdate(
                    "ALTER TABLE user_following " +
                            "ADD CONSTRAINT user_following_follow_fk " +
                            "FOREIGN KEY (followingid) REFERENCES users(authorid) " +
                            "DEFERRABLE INITIALLY DEFERRED;"
            );
            stmt.executeUpdate(
                    "ALTER TABLE user_followers " +
                            "ADD CONSTRAINT user_followers_pkey PRIMARY KEY (authorid, followerid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE user_followers " +
                            "ADD CONSTRAINT user_followers_author_fk " +
                            "FOREIGN KEY (authorid) REFERENCES users(authorid) " +
                            "DEFERRABLE INITIALLY DEFERRED;"
            );
            stmt.executeUpdate(
                    "ALTER TABLE user_followers " +
                            "ADD CONSTRAINT user_followers_follower_fk " +
                            "FOREIGN KEY (followerid) REFERENCES users(authorid) " +
                            "DEFERRABLE INITIALLY DEFERRED;"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipes " +
                            "ADD CONSTRAINT recipes_pkey PRIMARY KEY (recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipes " +
                            "ADD CONSTRAINT recipes_author_fk " +
                            "FOREIGN KEY (authorid) REFERENCES users(authorid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_favorite " +
                            "ADD CONSTRAINT recipe_favorite_pkey PRIMARY KEY (recipeid, favoriteusers);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_favorite " +
                            "ADD CONSTRAINT recipe_favorite_recipe_fk " +
                            "FOREIGN KEY (recipeid) REFERENCES recipes(recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_favorite " +
                            "ADD CONSTRAINT recipe_favorite_user_fk " +
                            "FOREIGN KEY (favoriteusers) REFERENCES users(authorid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_keywords " +
                            "ADD CONSTRAINT recipe_keywords_pkey PRIMARY KEY (recipeid, sequence);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_keywords " +
                            "ADD CONSTRAINT recipe_keywords_recipe_fk " +
                            "FOREIGN KEY (recipeid) REFERENCES recipes(recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_ingredients " +
                            "ADD CONSTRAINT recipe_ingredients_pkey PRIMARY KEY (recipeid, sequence);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_ingredients " +
                            "ADD CONSTRAINT recipe_ingredients_recipe_fk " +
                            "FOREIGN KEY (recipeid) REFERENCES recipes(recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_nutrition " +
                            "ADD CONSTRAINT recipe_nutrition_pkey PRIMARY KEY (recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_nutrition " +
                            "ADD CONSTRAINT recipe_nutrition_recipe_fk " +
                            "FOREIGN KEY (recipeid) REFERENCES recipes(recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_descriptions " +
                            "ADD CONSTRAINT recipe_descriptions_pkey PRIMARY KEY (recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_descriptions " +
                            "ADD CONSTRAINT recipe_descriptions_recipe_fk " +
                            "FOREIGN KEY (recipeid) REFERENCES recipes(recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_instructions " +
                            "ADD CONSTRAINT recipe_instructions_pkey PRIMARY KEY (recipeid, step);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_instructions " +
                            "ADD CONSTRAINT recipe_instructions_recipe_fk " +
                            "FOREIGN KEY (recipeid) REFERENCES recipes(recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_times " +
                            "ADD CONSTRAINT recipe_times_pkey PRIMARY KEY (recipeid, totaltime);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE recipe_times " +
                            "ADD CONSTRAINT recipe_times_recipe_fk " +
                            "FOREIGN KEY (recipeid) REFERENCES recipes(recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE reviews " +
                            "ADD CONSTRAINT reviews_pkey PRIMARY KEY (reviewid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE reviews " +
                            "ADD CONSTRAINT reviews_recipe_fk " +
                            "FOREIGN KEY (recipeid) REFERENCES recipes(recipeid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE reviews " +
                            "ADD CONSTRAINT reviews_author_fk " +
                            "FOREIGN KEY (authorid) REFERENCES users(authorid);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE user_likes_reviews " +
                            "ADD CONSTRAINT user_likes_reviews_pkey PRIMARY KEY (reviewid, likereviewauthor);"
            );
            stmt.executeUpdate(
                    "ALTER TABLE user_likes_reviews " +
                            "ADD CONSTRAINT user_likes_reviews_review_fk " +
                            "FOREIGN KEY (reviewid) REFERENCES reviews(reviewid) DEFERRABLE INITIALLY DEFERRED;"
            );
            stmt.executeUpdate(
                    "ALTER TABLE user_likes_reviews " +
                            "ADD CONSTRAINT user_likes_reviews_author_fk " +
                            "FOREIGN KEY (likereviewauthor) REFERENCES users(authorid);"
            );
        }catch (SQLException e) {
            System.out.println("addConstraintsAndIndexes 失败：");
            e.printStackTrace();
        }
    }
    private static void createtablesForLoad() {
        String sql1 = "create table USERS(\n" +
                "    AuthorId integer,\n" +
                "    AuthorName varchar,\n" +
                "    Gender varchar,\n" +
                "    Age integer,\n" +
                "    Followers integer,\n" +
                "    Following integer\n" +
                ");";

        String sql2 = "create table USER_FOllOWING(\n" +
                "    AuthorId integer,\n" +
                "    FollowingId integer\n" +
                ");";

        String sql3 = "create table USER_FOLLOWERS(\n" +
                "    AuthorId integer,\n" +
                "    FollowerId integer\n" +
                ");";

        String sql4 = "create table RECIPES (\n" +
                "    RecipeId integer,\n" +
                "    Name varchar,\n" +
                "    AuthorId integer\n" +
                ");";

        String sql5 = "create table RECIPE_FAVORITE(\n" +
                "    RecipeId integer,\n" +
                "    FavoriteUsers integer\n" +
                ");";

        String sql6 = "create table RECIPE_KEYWORDS(\n" +
                "    RecipeId integer,\n" +
                "    KeyWord varchar,\n" +
                "    Sequence integer\n" +
                ");";

        String sql7 = "create table RECIPE_INGREDIENTS(\n" +
                "    RecipeId integer,\n" +
                "    IngredientPart varchar,\n" +
                "    Sequence integer\n" +
                ");";

        String sql8 = "create table RECIPE_NUTRITION(\n" +
                "    RecipeId integer,\n" +
                "    Calories numeric,\n" +
                "    FatContent numeric,\n" +
                "    SaturatedFatContent numeric,\n" +
                "    CholesterolContent numeric,\n" +
                "    SodiumContent numeric,\n" +
                "    CarbohydrateContent numeric,\n" +
                "    FiberContent numeric,\n" +
                "    SugarContent numeric,\n" +
                "    ProteinContent numeric\n" +
                ");";

        String sql9 = "create table RECIPE_DESCRIPTIONS(\n" +
                "    RecipeId integer,\n" +
                "    Description varchar,\n" +
                "    RecipeServings integer,\n" +
                "    RecipeYields numeric,\n" +
                "    RecipeCategory varchar,\n" +
                "    DataPublished varchar,\n" +
                "    AggregatedRating numeric,\n" +
                "    ReviewCount numeric\n" +
                ");";

        String sql10 = "create table RECIPE_INSTRUCTIONS(\n" +
                "    RecipeId integer,\n" +
                "    Step integer,\n" +
                "    RecipeInstrutions varchar\n" +
                ");";

        String sql11 = "create table RECIPE_TIMES(\n" +
                "    RecipeId integer,\n" +
                "    CookTime varchar,\n" +
                "    PrepTime varchar,\n" +
                "    TotalTime varchar\n" +
                ");";

        String sql12 = "create table REVIEWS(\n" +
                "    ReviewId integer,\n" +
                "    RecipeId integer,\n" +
                "    AuthorId integer,\n" +
                "    Rating numeric,\n" +
                "    Review varchar,\n" +
                "    DataSubmitted varchar,\n" +
                "    DataModified varchar\n" +
                ");";

        String sql13 = "create table USER_LIKES_REVIEWS(\n" +
                "    ReviewId integer,\n" +
                "    LikeReviewAuthor integer\n" +
                ");";

        try {
            Statement stmt = con.createStatement();
            stmt.executeUpdate(sql1);
            stmt.executeUpdate(sql2);
            stmt.executeUpdate(sql3);
            stmt.executeUpdate(sql4);
            stmt.executeUpdate(sql5);
            stmt.executeUpdate(sql6);
            stmt.executeUpdate(sql7);
            stmt.executeUpdate(sql8);
            stmt.executeUpdate(sql9);
            stmt.executeUpdate(sql10);
            stmt.executeUpdate(sql11);
            stmt.executeUpdate(sql12);
            stmt.executeUpdate(sql13);
            con.commit();
        } catch (Exception e) {
            System.out.println("create表格时失败（导入专用版本）");
            e.printStackTrace();
        }
    }
    public static String subtract(String s1, String s2) {
        try {
            long sec1 = parseDurationToSeconds(s1);
            long sec2 = parseDurationToSeconds(s2);
            long diff = sec2 - sec1;
            return formatSecondsToDuration(diff);
        } catch (Exception e){
            return ("");
        }
    }
    private static long parseDurationToSeconds(String s) {
        long weeks = 0, days = 0, hours = 0, minutes = 0, seconds = 0;
        boolean inTime = false;
        StringBuilder num = new StringBuilder();
        for (int i = 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == 'T') {
                inTime = true;
                continue;
            }
            if (Character.isDigit(c)) {
                num.append(c);
                continue;
            }
            long value = Long.parseLong(num.toString());
            num.setLength(0);
            switch (c) {
                case 'W': weeks = value;break;
                case 'D': days = value;break;
                case 'H': hours = value;break;
                case 'M': minutes = value;break;
                case 'S': seconds = value;break;
                default: break;
            }
        }
        long total = 0;
        total += weeks * 7L * 24 * 3600;
        total += days * 24L * 3600;
        total += hours * 3600L;
        total += minutes * 60L;
        total += seconds;
        return total;
    }
    private static String formatSecondsToDuration(long s) {
        if (s == 0) {
            return "PT0S";  // 统一 0 的表示方式
        }
        long weeks = s / (7L * 24 * 3600);
        s %= 7L * 24 * 3600;
        long days = s / (24L * 3600);
        s %= 24L * 3600;
        long hours = s / 3600;
        s %= 3600;
        long minutes = s / 60;
        s %= 60;
        long seconds = s;
        StringBuilder sb = new StringBuilder();
        sb.append('P');
        if (weeks > 0) sb.append(weeks).append('W');
        if (days > 0) sb.append(days).append('D');
        if (hours > 0 || minutes > 0 || seconds > 0) {
            sb.append('T');
            if (hours > 0)   sb.append(hours).append('H');
            if (minutes > 0) sb.append(minutes).append('M');
            if (seconds > 0) sb.append(seconds).append('S');
        }
        return sb.toString();
    }
}