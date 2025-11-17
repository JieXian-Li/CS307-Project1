package Loader;//
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.net.DatagramPacket;
import java.util.*;
import java.sql.*;//
public class MysqlLoader {
    private static String host = "localhost";
    private static String dbname = "lab";
    private static String user = "root";
    private static String pwd = "24680@Wyc";
    private static String port = "3306";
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
        createtables();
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
        closedatabase();
        System.out.println("消耗的时间是"+(end - start)+"ms");
    }
    private static void readofusers(String csvPaths) {
        Map<Integer, List<String>> followerCache = new HashMap<>();
        Map<Integer, List<String>> followingCache = new HashMap<>();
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
                    f1 = followersId.length;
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
                    f2 = followingsId.length;
                    cha--;
                } else {
                    f2 = 0;
                }
                fillusers(AuthorId,AuthorName,Gender,age,f1,f2);
                followerCache.put(AuthorId, Arrays.asList(followersId));
                followingCache.put(AuthorId, Arrays.asList(followingsId));
                if (usercount>=3000){
                    try {
                        users.executeBatch();
                        users.clearBatch();
                    } catch (SQLException e){
                        giveException(e);
                    }
                    usercount=0;
                }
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
        for (Map.Entry<Integer, List<String>> entry : followingCache.entrySet()) {
            int authorId = entry.getKey();
            String[] followingsId2 = entry.getValue().toArray(new String[0]);
            fillfollowings(authorId, followingsId2);
            followingcount += followingsId2.length;
            if (followingcount >= 10000) {
                try {
                    followings.executeBatch();
                    followings.clearBatch();
                    con.commit();
                } catch (SQLException e) {
                    giveException(e);
                }
                followingcount = 0;
            }
        }
        try {
            followings.executeBatch();
            followings.clearBatch();
            con.commit();
        } catch (SQLException e) {
            giveException(e);
        }
        for (Map.Entry<Integer, List<String>> entry : followerCache.entrySet()) {
            int authorId = entry.getKey();
            String[] followersId2 = entry.getValue().toArray(new String[0]);
            fillfollowers(authorId, followersId2);
            followerscount += followersId2.length;
            if (followerscount >= 10000) {
                try {
                    followers.executeBatch();
                    followers.clearBatch();
                    con.commit();
                } catch (SQLException e) {
                    giveException(e);
                }
                followerscount = 0;
            }
        }
        if (followerscount > 0) {
            try {
                followers.executeBatch();
                followers.clearBatch();
                con.commit();
            } catch (SQLException e) {
                giveException(e);
            }
        }
    }
    private static void readofreviews(String csvPaths) {
        Map<Integer, List<String>> LikeCache = new HashMap<>();
        int[] seen = new int[1410000];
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
                    s = s.replace("\"\"","");
                    if (s.substring(s.length()-1).equals("\"")){
                        int index0 = s.lastIndexOf(",\"");
                        String substring = s.substring(index0+2,s.length()-1);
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
                    fillreviews(reviewId,recipeId,AuthorId,AuthorName,Rating,Review,DateSubmitted,DateModified);
                    LikeCache.put(reviewId, Arrays.asList(Likes));
                    try {
                        if (reviewscount>=5000){
                            reviews.executeBatch();
                            con.commit();
                            reviews.clearBatch();
                            reviewscount = 0;
                        }
                    } catch (SQLException e){
                        giveException(e);
                    }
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
        for (Map.Entry<Integer, List<String>> entry : LikeCache.entrySet()) {
            int reviewId = entry.getKey();
            String[] likes = entry.getValue().toArray(new String[0]);
            filllikes(reviewId, likes);
            likesreviewscount += likes.length;
            if (likesreviewscount >= 10000) {
                try {
                    likesreviews.executeBatch();
                    likesreviews.clearBatch();
                    con.commit();
                } catch (SQLException e) {
                    giveException(e);
                }
                likesreviewscount = 0;
            }
        }
        if (likesreviewscount > 0) {
            try {
                likesreviews.executeBatch();
                likesreviews.clearBatch();
                con.commit();
            } catch (SQLException e) {
                giveException(e);
            }
        }
    }
    private static void readofrecipes(String csvPaths) {
        int[]seen =  new int[530000];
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
                    s=s.replace("\"\"","");
                    if (s.substring(s.length()-1).equals("\"")){
                        int index0 = s.lastIndexOf(",\"");
                        String substring = s.substring(index0+2,s.length()-1);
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
                    } else if (s1[10 + cha1 + cha2].contains("\"")) {
                        int index = sb.indexOf(",\"");
                        int index2 = sb.indexOf("\",",index+2);
                        String substring = sb.substring(index+2,index2);
                        sb.delete(index,index2+1);
                        Keywords[0] = substring;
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
                    } else if (s1[11 + cha1 + cha2+cha3].contains("\"")) {
                        int index = sb.indexOf(",\"");
                        int index2 = sb.indexOf("\",",index+2);
                        String substring = sb.substring(index+2,index2);
                        sb.delete(index,index2+1);
                        Ingredients[0] =substring;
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
                    } else if (s1[25+cha].contains("\"")) {
                        int index = sb.indexOf(",\"");
                        int index2 = sb.indexOf("\",",index+2);
                        String substring = sb.substring(index+2,index2);
                        sb.delete(index,index2+1);
                        RecipeInstructions[0] = substring;
                    }
                    lastRecipeId = RecipeId;
                    recipeSQL(RecipeId,Name,AuthorId,AuthorName,CookTime,PrepTime,TotalTime,DatePublished,Description, RecipeCategory,AggregatedRating,ReviewCount,Content,RecipeServings,RecipeYield,Keywords,Ingredients, RecipeInstructions,FavoriteUsers);
                } catch (Exception e){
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
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch(Exception e) {
            System.err.println("Cannot find the MySQL driver. Check CLASSPATH.");
            System.exit(1);
        }
        String url = "jdbc:mysql://" + host + "/" + dbname
                + "?useSSL=false&serverTimezone=UTC&useUnicode=true"
                + "&characterEncoding=UTF-8&rewriteBatchedStatements=true";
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
        System.out.println("Database connection established");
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
            System.out.println(count);
            System.out.println("下一个异常: " + next.getMessage());
            next = next.getNextException();
        }
        e.printStackTrace();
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
            String sql12 = "insert into REVIEWS(ReviewId, RecipeId,  Rating, Review, DataSubmitted, DataModified)  values (?,?,?,?,?,?);";
            reviews = con.prepareStatement(sql12);
            String sql13 = "insert into USER_LIKES_REVIEWS(ReviewId, LikeReviewAuthor) values (?,?);";
            likesreviews = con.prepareStatement(sql13);
        } catch (Exception e){
            System.out.println("there is something when create sql statement");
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
            if (recipescount >= 5000) {
                recipes.executeBatch();
                nutrition.executeBatch();
                descriptions.executeBatch();
                times.executeBatch();
                con.commit();
                recipes.clearBatch();
                nutrition.clearBatch();
                descriptions.clearBatch();
                times.clearBatch();
                recipescount=0;
                if (favoritecount>=10000){
                    favorite.executeBatch();
                    con.commit();
                    favorite.clearBatch();
                    favoritecount = 0;
                }
                if (keywordscount >= 10000) {
                    keywords.executeBatch();
                    con.commit();
                    keywords.clearBatch();
                    keywordscount = 0;
                }
                if (ingredientscount >= 10000) {
                    ingredients.executeBatch();
                    con.commit();
                    ingredients.clearBatch();
                    ingredientscount = 0;
                }
                if (instructioncount >= 10000) {
                    instruction.executeBatch();
                    con.commit();
                    instruction.clearBatch();
                    instructioncount = 0;
                }
            }
        } catch (SQLException ex) {
            giveException(ex);
        }
    }
    private static String[] gouzao(String[] s1,String substring){
        s1 = substring.split(", ");
        return s1;
    }
    private static void fillreviews(int ReviewId,int RecipeId,int AuthorId,String AuthorName,int Rating,String Review,String DataSubmitted,String DataModified){
        try {
            if (ReviewId!=-1){
                reviewscount++;
                reviews.setInt(1,ReviewId);
                if (RecipeId!=-1) reviews.setInt(2,RecipeId);else reviews.setNull(2,Types.INTEGER);
                if (Rating!=-1) reviews.setInt(3,Rating);else reviews.setNull(3,Types.INTEGER);
                if (!Review.isEmpty()) reviews.setString(4,Review);else reviews.setNull(4,Types.VARCHAR);
                if (!DataSubmitted.isEmpty()) reviews.setString(5,DataSubmitted);else reviews.setNull(5,Types.VARCHAR);
                if (!DataModified.isEmpty()) reviews.setString(6,DataModified);else reviews.setNull(6,Types.VARCHAR);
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
        String sql1 = "CREATE TABLE USERS(\n" +
                "    AuthorId INT PRIMARY KEY,\n" +
                "    AuthorName TEXT,\n" +
                "    Gender TEXT,\n" +
                "    Age INT CHECK (Age >= 0),\n" +
                "    Followers INT,\n" +
                "    Following INT,\n" +
                "    CONSTRAINT users_composite_not_null CHECK (AuthorName IS NOT NULL OR Gender IS NOT NULL OR Age IS NOT NULL OR Followers IS NOT NULL OR Following IS NOT NULL)\n"+
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql2 = "CREATE TABLE USER_FOllOWING(\n" +
                "    AuthorId INT,\n" +
                "    FollowingId INT,\n" +
                "    FOREIGN KEY (AuthorId) REFERENCES USERS(AuthorId),\n" +
                "    FOREIGN KEY (FollowingId) REFERENCES USERS(AuthorId),\n" +
                "    PRIMARY KEY (AuthorId, FollowingId)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql3 = "CREATE TABLE USER_FOLLOWERS(\n" +
                "    AuthorId INT,\n" +
                "    FollowerId INT,\n" +
                "    FOREIGN KEY (AuthorId) REFERENCES USERS(AuthorId),\n" +
                "    FOREIGN KEY (FollowerId) REFERENCES USERS(AuthorId),\n" +
                "    PRIMARY KEY (AuthorId, FollowerId)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql4 = "CREATE TABLE RECIPES(\n" +
                "    RecipeId INT PRIMARY KEY,\n" +
                "    Name TEXT,\n" +
                "    AuthorId INT,\n" +
                "    FOREIGN KEY (AuthorId) REFERENCES USERS(AuthorId)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql5 = "CREATE TABLE RECIPE_FAVORITE(\n" +
                "    RecipeId INT,\n" +
                "    FavoriteUsers INT,\n" +
                "    FOREIGN KEY (RecipeId) REFERENCES RECIPES(RecipeId),\n" +
                "    FOREIGN KEY (FavoriteUsers) REFERENCES USERS(AuthorId),\n" +
                "    PRIMARY KEY (RecipeId, FavoriteUsers)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql6 = "CREATE TABLE RECIPE_KEYWORDS(\n" +
                "    RecipeId INT,\n" +
                "    KeyWord TEXT,\n" +
                "    Sequence INT,\n" +
                "    FOREIGN KEY (RecipeId) REFERENCES RECIPES(RecipeId),\n" +
                "    PRIMARY KEY (RecipeId, Sequence)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql7 = "CREATE TABLE RECIPE_INGREDIENTS(\n" +
                "    RecipeId INT,\n" +
                "    IngredientPart TEXT,\n" +
                "    Sequence INT,\n" +
                "    FOREIGN KEY (RecipeId) REFERENCES RECIPES(RecipeId),\n" +
                "    PRIMARY KEY (RecipeId, Sequence)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql8 = "CREATE TABLE RECIPE_NUTRITION(\n" +
                "    RecipeId INT PRIMARY KEY,\n" +
                "    Calories DECIMAL(10,2),\n" +
                "    FatContent DECIMAL(10,2),\n" +
                "    SaturatedFatContent DECIMAL(10,2),\n" +
                "    CholesterolContent DECIMAL(10,2),\n" +
                "    SodiumContent DECIMAL(10,2),\n" +
                "    CarbohydrateContent DECIMAL(10,2),\n" +
                "    FiberContent DECIMAL(10,2),\n" +
                "    SugarContent DECIMAL(10,2),\n" +
                "    ProteinContent DECIMAL(10,2),\n" +
                "    CONSTRAINT recipe_nutrition_composite_not_null CHECK (Calories IS NOT NULL OR FatContent IS NOT NULL OR SaturatedFatContent IS NOT NULL OR CholesterolContent IS NOT NULL OR SodiumContent IS NOT NULL OR CarbohydrateContent IS NOT NULL OR FiberContent IS NOT NULL OR SugarContent IS NOT NULL OR ProteinContent IS NOT NULL),\n"+
                "    FOREIGN KEY (RecipeId) REFERENCES RECIPES(RecipeId)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql9 = "CREATE TABLE RECIPE_DESCRIPTIONS(\n" +
                "    RecipeId INT PRIMARY KEY,\n" +
                "    Description TEXT,\n" +
                "    RecipeServings INT,\n" +
                "    RecipeYields DECIMAL(10,2),\n" +
                "    RecipeCategory TEXT,\n" +
                "    DataPublished TEXT,\n" +
                "    AggregatedRating DECIMAL(10,2),\n" +
                "    ReviewCount INT,\n" +
                "    CONSTRAINT recipe_descriptions_composite_not_null CHECK (Description IS NOT NULL OR RecipeServings IS NOT NULL OR RecipeYields IS NOT NULL OR RecipeCategory IS NOT NULL OR DataPublished IS NOT NULL OR AggregatedRating IS NOT NULL OR ReviewCount IS NOT NULL),\n" +
                "    FOREIGN KEY (RecipeId) REFERENCES RECIPES(RecipeId)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql10 = "CREATE TABLE RECIPE_INSTRUCTIONS(\n" +
                "    RecipeId INT,\n" +
                "    Step INT,\n" +
                "    RecipeInstrutions TEXT,\n" +
                "    FOREIGN KEY (RecipeId) REFERENCES RECIPES(RecipeId),\n" +
                "    PRIMARY KEY (RecipeId, Step)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql11 = "CREATE TABLE RECIPE_TIMES (\n" +
                "       RecipeId INT,\n" +
                "       CookTime VARCHAR(50),\n" +
                "       PrepTime VARCHAR(50),\n" +
                "       TotalTime VARCHAR(50),\n" +
                "       PRIMARY KEY (RecipeId, TotalTime),\n" +
                "       FOREIGN KEY (RecipeId) REFERENCES RECIPES(RecipeId)\n" +
                " ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql12 = "CREATE TABLE REVIEWS(\n" +
                "    ReviewId INT PRIMARY KEY,\n" +
                "    RecipeId INT,\n" +
                "    Rating DECIMAL(10,2),\n" +
                "    Review TEXT,\n" +
                "    DataSubmitted TEXT,\n" +
                "    DataModified TEXT,\n" +
                "    CONSTRAINT review_notnull_check CHECK(RecipeId IS NOT NULL OR Rating IS NOT NULL OR Review IS NOT NULL OR DataSubmitted IS NOT NULL OR DataModified IS NOT NULL) ,"+
                "    FOREIGN KEY (RecipeId) REFERENCES RECIPES(RecipeId)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String sql13 = "CREATE TABLE USER_LIKES_REVIEWS(\n" +
                "    ReviewId INT,\n" +
                "    LikeReviewAuthor INT,\n" +
                "    FOREIGN KEY (ReviewId) REFERENCES REVIEWS(ReviewId),\n" +
                "    FOREIGN KEY (LikeReviewAuthor) REFERENCES USERS(AuthorId),\n" +
                "    PRIMARY KEY (ReviewId, LikeReviewAuthor)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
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
        String sql0 = "SET FOREIGN_KEY_CHECKS = 0;";
        String sql1  = "DROP TABLE IF EXISTS recipe_keywords;";
        String sql2  = "DROP TABLE IF EXISTS recipe_ingredients;";
        String sql3  = "DROP TABLE IF EXISTS recipe_nutrition;";
        String sql4  = "DROP TABLE IF EXISTS recipe_descriptions;";
        String sql5  = "DROP TABLE IF EXISTS recipe_favorite;";
        String sql6  = "DROP TABLE IF EXISTS recipe_times;";
        String sql7  = "DROP TABLE IF EXISTS reviews;";
        String sql8  = "DROP TABLE IF EXISTS recipes;";
        String sql9  = "DROP TABLE IF EXISTS users;";
        String sql10 = "DROP TABLE IF EXISTS user_likes_reviews;";
        String sql11 = "DROP TABLE IF EXISTS user_followers;";
        String sql12 = "DROP TABLE IF EXISTS user_following;";
        String sql13 = "DROP TABLE IF EXISTS recipe_instructions;";
        String sql14 = "SET FOREIGN_KEY_CHECKS = 1;";
        try {
            Statement stmt = con.createStatement();
            stmt.executeUpdate(sql0);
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
            stmt.executeUpdate(sql14);
            con.commit();
        } catch (Exception e){
            System.out.println("drop表格时失败");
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