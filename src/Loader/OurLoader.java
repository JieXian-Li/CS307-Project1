package Loader;//
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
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
    private static PreparedStatement  recipes = null;
    private static PreparedStatement  users = null;
    private static PreparedStatement  likesreviews = null;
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
        /*long userstart = System.currentTimeMillis();
        readofusers(csvPaths[0]);
        long userend = System.currentTimeMillis();
        System.out.println("导入user文件消耗的时间是"+(userend - userstart)+"ms");*/
        long recipestart = System.currentTimeMillis();
        readofrecipes(csvPaths[1]);
        long recipesend = System.currentTimeMillis();
        System.out.println("导入recipe文件消耗的时间是"+(recipesend - recipestart)+"ms");
        /*long reviewstart = System.currentTimeMillis();
        readofreviews(csvPaths[2]);
        long reviewend = System.currentTimeMillis();
        System.out.println("导入review文件消耗的时间是"+(reviewend - reviewstart)+"ms");
        long end = System.currentTimeMillis();
        System.out.println("消耗的时间是"+(end - start)+"ms");*/
        try {
            con.close();
            con = null;
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    private static void fillusers(int AuthorId,String AuthorName,String gender,int age,int s1,int s2){
        try {
            users.setInt(1,AuthorId);
            users.setString(2,AuthorName);
            users.setString(3,gender);
            users.setInt(4,age);
            users.setInt(5,s1);
            users.setInt(6,s2);
            users.addBatch();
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
    private static void readofusers(String csvPaths) {
        Map<Integer, List<String>> followerCache = new HashMap<>();
        Map<Integer, List<String>> followingCache = new HashMap<>();
        try {
            String sql = "insert into USERS(AuthorId, AuthorName, Gender, Age, Followers, Following) values (?,?,?,?,?,?);";
            users = con.prepareStatement(sql);
            String sql2 = "insert into USER_FOllOWING(AuthorId, FollowingId) values(?,?);";
            followings = con.prepareStatement(sql2);
            String sql3 = "insert into USER_FOLLOWERS(Authorid, followerid) values (?,?);";
            followers = con.prepareStatement(sql3);
        } catch (Exception e){
            System.out.println("there is something when create sql statement");
        }
        int i = 0;
        boolean flag = false;
        int AuthorId = 0;
        String AuthorName = "";
        String Gender = "";
        int age = 0;
        int s1 = 0;
        int s2 = 0;
        String[] followersId = new String[1];
        String[] followingsId = new String[1];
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
                AuthorId = Integer.parseInt(columns[0]);
                AuthorName = columns[1];
                Gender = columns[2];
                if (((Gender.equals("Male"))||(Gender.equals("Female")))==false) {
                    String[]s = line.split("\"");
                    AuthorId = Integer.parseInt((s[0]).split(",")[0]);
                    AuthorName = s[1];
                    columns = s[2].split(",");
                    Gender = columns[1];
                    age = Integer.parseInt(columns[2]);
                    s1 = Integer.parseInt(columns[3]);
                    s2 = Integer.parseInt(columns[4]);
                } else {
                    age = Integer.parseInt(columns[3]);
                    s1 = Integer.parseInt(columns[4]);
                    s2 = Integer.parseInt(columns[5]);
                }
                followersId = new String[1];
                followingsId = new String[1];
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
                            s2 = 0;
                        } else if (length==2){
                            followingsId = columns2[1].split(",");
                            followersId[0] = "null";
                            s1 = 0;
                        } else{
                            followersId[0] = "null";
                            followingsId[0] = "null";
                            s1 = 0;
                            s2 = 0;
                        }
                    }
                } else if (s1==0){
                    followersId[0] = "null";
                    try {
                        followingsId = columns2[3].split(",");
                    }catch (Exception e){
                        followingsId[0] = "null";
                        s2 = 0;
                    }
                } else{
                    followingsId[0] = "null";
                    try {
                        followersId = columns2[1].split(",");
                    } catch (Exception e){
                        followersId[0] = "null";
                        s1 = 0;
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
                followerCache.put(AuthorId, Arrays.asList(followersId));
                followingCache.put(AuthorId, Arrays.asList(followingsId));
                fillusers(AuthorId,AuthorName,Gender,age,s1,s2);
                if (i>=5000){
                    try {
                        users.executeBatch();
                        con.commit();
                        users.clearBatch();
                    } catch (SQLException e){
                        giveException(e);
                    }
                    i=0;
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
        try {
            users.executeBatch();
            users.clearBatch();
            con.commit();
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
        int i = 0;
        int reviewId = 0;
        int recipeId = 0;
        int AuthorId = 0;
        String AuthorName = "";
        int Rating = 0;
        String Review = "";
        String DateSubmitted = "";
        String DateModified = "";
        String[] Likes = new String[1];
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
                    Likes = new String[1];
                    String[] columns2 = line.split("\"\"\"");
                    String[] columns3 = columns2[0].split(",\"");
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
    private static void fillrecipes(int RecipeId,String name,int AuthorId){
        try{
            recipes.setInt(1,RecipeId);
            recipes.setString(2,name);
            recipes.setInt(3,AuthorId);
            recipes.addBatch();
        }catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void fillfavorite(int RecipeId,String[] favorites){
        try{
            for (String s: favorites){
                if (s.isEmpty()==true) continue;
                followingcount++;
                favorite.setInt(1,RecipeId);
                favorite.setString(2,s);
                favorite.addBatch();
            }
        } catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void fillkeywords(int RecipeId,String[] Keywords){
        try{
            for (String s: Keywords){
                if (s.isEmpty()==true) continue;
                keywordscount++;
                keywords.setInt(1,RecipeId);
                keywords.setString(2,s);
                keywords.addBatch();
            }
        } catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void fillingredients(int RecipeId,String[] Ingredients){
        try{
            for (String s: Ingredients){
                if (s.isEmpty()==true) continue;
                ingredientscount++;
                ingredients.setInt(1,RecipeId);
                ingredients.setString(2,s);
                ingredients.addBatch();
            }
        } catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void fillnutrition(int RecipeId,float[] contents){
        try {
            nutrition.setInt(1,RecipeId);
            nutrition.setFloat(2,contents[0]);
            nutrition.setFloat(3,contents[1]);
            nutrition.setFloat(4,contents[2]);
            nutrition.setFloat(5,contents[3]);
            nutrition.setFloat(6,contents[4]);
            nutrition.setFloat(7,contents[5]);
            nutrition.setFloat(8,contents[6]);
            nutrition.setFloat(9,contents[7]);
            nutrition.setFloat(10,contents[8]);
            nutrition.addBatch();
        } catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void filldescription(int RecipeId,String description,int RecipeServings,float RecipeYield,String RecipeCategory,String DatePublished,float AggregatedRating,int ReviewCount){
        try {
            descriptions.setInt(1,RecipeId);
            descriptions.setString(2,description);
            descriptions.setInt(3,RecipeServings);
            descriptions.setFloat(4,RecipeYield);
            descriptions.setString(5,RecipeCategory);
            descriptions.setString(6,DatePublished);
            descriptions.setFloat(7,AggregatedRating);
            descriptions.setInt(8,ReviewCount);
            descriptions.addBatch();
        } catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void fillinstructions(int RecipeId,String[] instructions){
        int i = 0;
        try{
            for (String s: instructions){
                if (s.isEmpty()==true) continue;
                i++;
                instructioncount++;
                instruction.setInt(1,RecipeId);
                instruction.setInt(2,i);
                instruction.setString(3,s);
                instruction.addBatch();
            }
        } catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void filltimes(int RecipeId,String cooktime,String preptime,String totaltime){
        try {
            times.setInt(1,RecipeId);
            times.setString(2,cooktime);
            times.setString(3,preptime);
            times.setString(4,totaltime);
            times.addBatch();
        }catch (Exception e){
            System.out.println("there is something when put the data into the database");
        }
    }
    private static void readofrecipes(String csvPaths) {
        Set<Integer> seen = new HashSet<>();
        Map<Integer, List<String>> favoritesCache = new HashMap<>();
        try{
            String sql1 = "insert into RECIPES(RecipeId, Name, AuthorId) values (?,?,?);";
            recipes = con.prepareStatement(sql1);
            String sql2 = "insert into RECIPE_FAVORITE(RecipeId, FavoriteUsers) values(,);";
            favorite = con.prepareStatement(sql2);
            String sql3 = "insert into RECIPE_KEYWORDS(RecipeId, KeyWord) values (?,?);";
            keywords = con.prepareStatement(sql3);
            String sql4 = "insert into RECIPE_INGREDIENTS(RecipeId, IngredientPart) values (,);";
            ingredients = con.prepareStatement(sql4);
            String sql5 = "insert into RECIPE_NUTRITION(RecipeId, Calories, FatContent, SaturatedFatContent, CholesterolContent, SodiumContent, CarbohydrateContent, FiberContent, SugarContent, ProteinContent) values(?,?,?,?,?,?,?,?,?,?);";
            nutrition = con.prepareStatement(sql5);
            String sql6 = "insert into RECIPE_DESCRIPTIONS(RecipeId, Description, RecipeServings, RecipeYields, RecipeCategory, DataPublished, AggregatedRating, ReviewCount) values (?,?,?,?,?,?,?,?);";
            descriptions = con.prepareStatement(sql6);
            String sql7 = "insert into RECIPE_INSTRUCTIONS(recipeid, step, recipeinstrutions) values (?,?,?);";
            instruction = con.prepareStatement(sql7);
            String sql8 = "insert into RECIPE_TIMES(RecipeId, CookTime, PrepTime, TotalTime) values(?,?,?,?);";
            times = con.prepareStatement(sql8);
        } catch (Exception e){
            System.out.println("there is something when create sql statement");
        }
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
        float AggregatedRating = 0;
        int ReviewCount = 0;
        float[] Content = new float[9];
        int RecipeServings = 0;
        float RecipeYield = 0;
        String[] Keywords = new String[1];
        Keywords[0] = "null";
        String[] Ingredients = new String[1];
        Ingredients[0] = "null";
        String[] RecipeInstructions = new String[1];
        RecipeInstructions[0] = "null";
        String[] FavoriteUsers = new String[1];
        FavoriteUsers[0] = "null";
        try (BufferedReader br = new BufferedReader(new FileReader(csvPaths))) {
            String line;
            String nextline = br.readLine();
            String strHolder = "";
            boolean isHeader = true;  // 跳过表头
            while (true) {
                line = nextline;
                nextline = br.readLine();
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                FavoriteUsers = new String[1];
                FavoriteUsers[0] = "null";
                if (nextline!=null){
                   String text = nextline.split(",")[0];
                   if ((!text.matches("\\d+"))) {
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
                    String[] columns1 = line.split("\"\"\"");
                    if (columns1.length == 2) {
                        FavoriteUsers = columns1[1].split(",");
                    } else {
                        FavoriteUsers[0] = "null";
                    }
                    String[] columns2 = line.split("\"c\\(");
                    String[] columns3 = columns2[0].split("\"");
                    if (columns3.length == 1) {
                        String[] columns4 = columns2[0].split(",");
                        RecipeId = Integer.parseInt(columns4[0]);
                        Name = columns4[1];
                        System.out.println(columns4[2]);
                        AuthorId = Integer.parseInt(columns4[2]);
                        AuthorName = columns4[3];
                        CookTime = columns4[4];
                        PrepTime = columns4[5];
                        TotalTime = columns4[6];
                        DatePublished = columns4[7];
                        Description = columns4[8];
                        RecipeCategory = columns4[9];
                    } else if (columns3.length == 3) {
                        String[] columns6 = columns3[0].split(",");
                        if (columns6.length == 1) {
                            RecipeId = Integer.parseInt(columns6[0]);
                            Name = columns3[1];
                            String[] columns4 = columns3[2].split(",");
                            System.out.println(columns3[2]);
                            AuthorId = Integer.parseInt(columns4[1]);
                            AuthorName = columns4[2];
                            CookTime = columns4[3];
                            PrepTime = columns4[4];
                            TotalTime = columns4[5];
                            DatePublished = columns4[6];
                            Description = columns4[7];
                            RecipeCategory = columns4[8];
                        } else{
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
                    } else{
                        RecipeId = Integer.parseInt(columns3[0].split(",")[0]);
                        Name = columns3[1];
                        String[] columns4 = columns3[2].split(",");
                        System.out.println(columns3[2]);
                        AuthorId = Integer.parseInt(columns4[1]);
                        AuthorName = columns4[2];
                        CookTime = columns4[3];
                        PrepTime = columns4[4];
                        TotalTime = columns4[5];
                        DatePublished = columns4[6];
                        Description = columns3[3];
                        RecipeCategory = columns3[4].substring(1, columns3[4].length() - 1);
                    }
                    if (columns2.length==4) {
                        String[] c2 = columns2[1].split("\\)\",")[0].split("\"\"");
                        Keywords = new String[(c2.length + 1) / 2];
                        int point = 0;
                        int j = 1;
                        while (point < Keywords.length) {
                            Keywords[point] = c2[j];
                            point++;
                            j += 2;
                        }
                        String[] columns5 = columns2[2].split("\\)\",");
                        String[] c3 = columns5[0].split("\"\"");
                        Ingredients = new String[(c3.length + 1) / 2];
                        point = 0;
                        j = 1;
                        while (point < Ingredients.length) {
                            Ingredients[point] = c3[j];
                            point++;
                            j += 2;
                        }
                        String[] columns6 = columns5[1].split(",", -1);
                        AggregatedRating = returnfloat(columns6[0]);
                        ReviewCount = (int) returnfloat(columns6[1]);
                        Content[0] = returnfloat(columns6[2]);
                        Content[1] = returnfloat(columns6[3]);
                        Content[2] = returnfloat(columns6[4]);
                        Content[3] = returnfloat(columns6[5]);
                        Content[4] = returnfloat(columns6[6]);
                        Content[5] = returnfloat(columns6[7]);
                        Content[6] = returnfloat(columns6[8]);
                        Content[7] = returnfloat(columns6[9]);
                        Content[8] = returnfloat(columns6[10]);
                        RecipeServings = (int) returnfloat(columns6[11]);
                        RecipeYield = returnfloat(columns6[12]);
                        String[] c1 = columns2[3].split("\\)\",")[0].split("\"\",");
                        RecipeInstructions = new String[(c1.length)];
                        for (int k = 1; k < c1.length - 1; k++) {
                            RecipeInstructions[k] = c1[k].substring(3);
                        }
                        RecipeInstructions[0] = c1[0].substring(2);
                        RecipeInstructions[c1.length - 1] = c1[c1.length - 1].substring(3, c1[c1.length - 1].length() - 2);
                    } else{

                    }
                    if (FavoriteUsers.length == 1) {
                        if (FavoriteUsers[0].equals("null")) {
                            ReviewCount = 0;
                        } else {
                            try {
                                ReviewCount = Integer.parseInt(FavoriteUsers[0]);
                            } catch (NumberFormatException e) {
                                System.out.println(line);
                                for (String s: FavoriteUsers) {
                                    System.out.println(s);
                                }
                                System.exit(0);
                            }
                        }
                    }
                    System.out.println(line);
                    System.out.println(RecipeId + " " + Name + " " + AuthorId + " " + AuthorName + " " + CookTime + " " + PrepTime + " " + TotalTime + " " + DatePublished);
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
                    System.out.println();
                    if (RecipeId==39) {
                        System.exit(0);
                    }


                    /*fillrecipes(RecipeId,Name,AuthorId);
                    favoritesCache.put(AuthorId, Arrays.asList(FavoriteUsers));
                    fillkeywords(RecipeId,Keywords);
                    fillingredients(RecipeId,Ingredients);
                    fillnutrition(RecipeId,Content);
                    filldescription(RecipeId,Description,RecipeServings,RecipeYield,RecipeCategory,DatePublished,AggregatedRating,ReviewCount);
                    fillinstructions(RecipeId,RecipeInstructions);
                    filltimes(RecipeId,CookTime,PrepTime,TotalTime);
                    try {
                        if (i >= 5000) {
                            recipes.executeBatch();
                            recipes.clearBatch();
                            con.commit();
                            nutrition.executeBatch();
                            nutrition.clearBatch();
                            con.commit();
                            descriptions.executeBatch();
                            descriptions.clearBatch();
                            con.commit();
                            times.executeBatch();
                            times.clearBatch();
                            con.commit();
                            if (keywordscount >= 10000) {
                                keywords.executeBatch();
                                keywords.clearBatch();
                                con.commit();
                                keywordscount = 0;
                            }
                            if (ingredientscount >= 10000) {
                                ingredients.executeBatch();
                                ingredients.clearBatch();
                                con.commit();
                                ingredientscount = 0;
                            }
                            if (instructioncount >= 10000) {
                                instruction.executeBatch();
                                instruction.clearBatch();
                                con.commit();
                                instructioncount = 0;
                            }
                        }
                    } catch (SQLException ex) {
                        giveException(ex);
                    }*/
                    if (nextline == null) {
                        break;
                    }
                } catch (Exception e){
                    System.out.println(line);
                    System.out.println("未知错误？？？？？？？");
                    e.printStackTrace();
                    System.exit(0);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
        /*try {
            recipes.executeBatch();
            recipes.clearBatch();
            con.commit();
            nutrition.executeBatch();
            nutrition.clearBatch();
            con.commit();
            descriptions.executeBatch();
            descriptions.clearBatch();
            con.commit();
            times.executeBatch();
            times.clearBatch();
            con.commit();
            keywords.executeBatch();
            keywords.clearBatch();
            con.commit();
            keywordscount=0;
            ingredients.executeBatch();
            ingredients.clearBatch();
            con.commit();
            ingredientscount=0;
            instruction.executeBatch();
            instruction.clearBatch();
            con.commit();
            instructioncount=0;
        } catch (SQLException e){
            giveException(e);
        }
        for (Map.Entry<Integer, List<String>> entry : favoritesCache.entrySet()) {
            int RecipesId = entry.getKey();
            String[] favoriteId = entry.getValue().toArray(new String[0]);
            fillfavorite(RecipesId, favoriteId);
            favoritecount += favoriteId.length;
            if (favoritecount >= 10000) {
                try {
                    favorite.executeBatch();
                    favorite.clearBatch();
                    con.commit();
                } catch (SQLException e) {
                    giveException(e);
                }
                favoritecount = 0;
            }
        }
        if (favoritecount > 0) {
            try {
                favorite.executeBatch();
                favorite.clearBatch();
                con.commit();
            } catch (SQLException e) {
                giveException(e);
            }
        }*/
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
            try {
                float f = Float.parseFloat(s);
                return f;
            } catch (NumberFormatException e) {
                return -1;
            }
        } else return 0;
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
}