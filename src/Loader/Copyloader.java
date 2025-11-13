package Loader;//
import java.io.*;
import java.net.DatagramPacket;
import java.util.*;
import java.sql.*;//
import org.postgresql.PGConnection;
import org.postgresql.copy.PGCopyOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
public class Copyloader {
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
        long userstart = System.currentTimeMillis();
        copyUsersByCopy(csvPaths[0]);
        long userend = System.currentTimeMillis();
        System.out.println("COPY 导入 user 的时间是 " + (userend - userstart) + "ms");
        long recipeStart = System.currentTimeMillis();
        copyRecipesByCopy(csvPaths[1]);
        long recipeEnd = System.currentTimeMillis();
        System.out.println("COPY 导入 recipes 的时间是: " + (recipeEnd - recipeStart) + "ms");
        long reviewStart = System.currentTimeMillis();
        copyReviewsByCopy(csvPaths[2]);
        long reviewEnd = System.currentTimeMillis();
        System.out.println("COPY 导入 reviews 用时: " + (reviewEnd - reviewStart) + "ms");
        long end = System.currentTimeMillis();
        addConstraintsAndIndexes();
        System.out.println("消耗的时间是"+(end - start)+"ms");
    }
    private static void copyUsersByCopy(String csvPath) {
        try (Connection conUsers = newConnection();
             Connection conFollowers = newConnection();
             Connection conFollowing = newConnection();
             ) {PGConnection pgUsers = toPG(conUsers);
            PGConnection pgFollowers = toPG(conFollowers);
            PGConnection pgFollowing = toPG(conFollowing);
            String sqlUsers = "COPY USERS(AuthorId, AuthorName, Gender, Age, Followers, Following) " +
                    "FROM STDIN WITH (FORMAT csv)";
            String sqlFollowers = "COPY USER_FOLLOWERS(AuthorId, FollowerId) " +
                    "FROM STDIN WITH (FORMAT csv)";
            String sqlFollowing = "COPY USER_FOllOWING(AuthorId, FollowingId) " +
                    "FROM STDIN WITH (FORMAT csv)";
            try (PGCopyOutputStream usersCopy = new PGCopyOutputStream(pgUsers, sqlUsers);
                 PGCopyOutputStream followersCopy = new PGCopyOutputStream(pgFollowers, sqlFollowers);
                 PGCopyOutputStream followingCopy = new PGCopyOutputStream(pgFollowing, sqlFollowing);
                 BufferedWriter usersWriter = new BufferedWriter(new OutputStreamWriter(usersCopy,StandardCharsets.UTF_8));
                 BufferedWriter followersWriter = new BufferedWriter(new OutputStreamWriter(followersCopy,StandardCharsets.UTF_8));
                 BufferedWriter followingWriter = new BufferedWriter(new OutputStreamWriter(followingCopy,StandardCharsets.UTF_8));
                 BufferedReader br = new BufferedReader(new FileReader(csvPath, StandardCharsets.UTF_8))
            ) {
                String line;
                boolean isHeader = true;
                int i = 0;
                while ((line = br.readLine()) != null) {
                    i++;
                    if (isHeader) {
                        isHeader = false;
                        continue;
                    }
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
                    String[] s1 = sb.toString().split(",", -1);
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
                    s1 = sb.toString().split(",", -1);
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
                    s1 = sb.toString().split(",", -1);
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
                    String usersLine = AuthorId + "," + escapeCsv(AuthorName) + "," + escapeCsv(Gender) + "," + (age >= 0 ? age : "") + "," + (f1 >= 0 ? f1 : "") + "," + (f2 >= 0 ? f2 : "");
                    usersWriter.write(usersLine);
                    usersWriter.newLine();
                    for (String fid : followersId) {
                        if ("null".equals(fid) || fid.isEmpty()) continue;
                        String followersLine = AuthorId + "," + fid;
                        followersWriter.write(followersLine);
                        followersWriter.newLine();
                    }
                    for (String fid : followingsId) {
                        if ("null".equals(fid) || fid.isEmpty()) continue;
                        String followingLine = AuthorId + "," + fid;
                        followingWriter.write(followingLine);
                        followingWriter.newLine();
                    }
                    if (i % 100000 == 0) {
                        usersWriter.flush();
                        followersWriter.flush();
                        followingWriter.flush();
                    }
                }
                usersWriter.flush();
                followersWriter.flush();
                followingWriter.flush();
            }
            conUsers.commit();
            conFollowers.commit();
            conFollowing.commit();
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("COPY 导入 users 失败");
        }
    }
    private static void copyRecipesByCopy(String csvPath) {
        try (Connection conRecipes      = newConnection();
             Connection conFavorite     = newConnection();
             Connection conKeywords     = newConnection();
             Connection conIngredients  = newConnection();
             Connection conNutrition    = newConnection();
             Connection conDescriptions = newConnection();
             Connection conInstructions = newConnection();
             Connection conTimes        = newConnection();
        ) {PGConnection pgRecipes      = toPG(conRecipes);
            PGConnection pgFavorite     = toPG(conFavorite);
            PGConnection pgKeywords     = toPG(conKeywords);
            PGConnection pgIngredients  = toPG(conIngredients);
            PGConnection pgNutrition    = toPG(conNutrition);
            PGConnection pgDescriptions = toPG(conDescriptions);
            PGConnection pgInstructions = toPG(conInstructions);
            PGConnection pgTimes        = toPG(conTimes);
            String sqlRecipes = "COPY RECIPES(RecipeId, Name, AuthorId) " + "FROM STDIN WITH (FORMAT csv)";
            String sqlFavorite = "COPY RECIPE_FAVORITE(RecipeId, FavoriteUsers) " + "FROM STDIN WITH (FORMAT csv)";
            String sqlKeywords = "COPY RECIPE_KEYWORDS(RecipeId, KeyWord, Sequence) " + "FROM STDIN WITH (FORMAT csv)";
            String sqlIngredients = "COPY RECIPE_INGREDIENTS(RecipeId, IngredientPart, Sequence) " + "FROM STDIN WITH (FORMAT csv)";
            String sqlNutrition = "COPY RECIPE_NUTRITION(RecipeId, Calories, FatContent, SaturatedFatContent, " + "CholesterolContent, SodiumContent, CarbohydrateContent, FiberContent, " + "SugarContent, ProteinContent) " + "FROM STDIN WITH (FORMAT csv)";
            String sqlDescriptions = "COPY RECIPE_DESCRIPTIONS(RecipeId, Description, RecipeServings, RecipeYields, " + "RecipeCategory, DataPublished, AggregatedRating, ReviewCount) " + "FROM STDIN WITH (FORMAT csv)";
            String sqlInstructions = "COPY RECIPE_INSTRUCTIONS(RecipeId, Step, RecipeInstrutions) " + "FROM STDIN WITH (FORMAT csv)";
            String sqlTimes = "COPY RECIPE_TIMES(RecipeId, CookTime, PrepTime, TotalTime) " + "FROM STDIN WITH (FORMAT csv)";
            try (PGCopyOutputStream recipesCopy      = new PGCopyOutputStream(pgRecipes,      sqlRecipes);
                 PGCopyOutputStream favoriteCopy     = new PGCopyOutputStream(pgFavorite,     sqlFavorite);
                 PGCopyOutputStream keywordsCopy     = new PGCopyOutputStream(pgKeywords,     sqlKeywords);
                 PGCopyOutputStream ingredientsCopy  = new PGCopyOutputStream(pgIngredients,  sqlIngredients);
                 PGCopyOutputStream nutritionCopy    = new PGCopyOutputStream(pgNutrition,    sqlNutrition);
                 PGCopyOutputStream descriptionsCopy = new PGCopyOutputStream(pgDescriptions, sqlDescriptions);
                 PGCopyOutputStream instructionsCopy = new PGCopyOutputStream(pgInstructions, sqlInstructions);
                 PGCopyOutputStream timesCopy        = new PGCopyOutputStream(pgTimes,        sqlTimes);
                 BufferedWriter recipesWriter      = new BufferedWriter(new OutputStreamWriter(recipesCopy,      StandardCharsets.UTF_8));
                 BufferedWriter favoriteWriter     = new BufferedWriter(new OutputStreamWriter(favoriteCopy,     StandardCharsets.UTF_8));
                 BufferedWriter keywordsWriter     = new BufferedWriter(new OutputStreamWriter(keywordsCopy,     StandardCharsets.UTF_8));
                 BufferedWriter ingredientsWriter  = new BufferedWriter(new OutputStreamWriter(ingredientsCopy,  StandardCharsets.UTF_8));
                 BufferedWriter nutritionWriter    = new BufferedWriter(new OutputStreamWriter(nutritionCopy,    StandardCharsets.UTF_8));
                 BufferedWriter descriptionsWriter = new BufferedWriter(new OutputStreamWriter(descriptionsCopy, StandardCharsets.UTF_8));
                 BufferedWriter instructionsWriter = new BufferedWriter(new OutputStreamWriter(instructionsCopy, StandardCharsets.UTF_8));
                 BufferedWriter timesWriter        = new BufferedWriter(new OutputStreamWriter(timesCopy,        StandardCharsets.UTF_8));
                 BufferedReader br = new BufferedReader(new FileReader(csvPath, StandardCharsets.UTF_8))
            ) {
                String line;
                String nextline = br.readLine();
                String strHolder = "";
                boolean isHeader = true;
                int lastRecipeId = -1;
                int lineCount = 0;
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
                    for (int j = 0; j < 9; j++) {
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
                    if (line == null) break;
                    if (isHeader) {
                        isHeader = false;
                        continue;
                    }
                    if (nextline != null) {
                        String text = nextline.split(",")[0];
                        if ((!text.matches("\\d+"))) {
                            strHolder = strHolder + line;
                            continue;
                        }
                        if ((lastRecipeId - Integer.parseInt(text)) > 5 ||
                                (Integer.parseInt(text) - lastRecipeId) > 5) {
                            strHolder = strHolder + line;
                            continue;
                        }
                    }
                    String text2 = line.split(",")[0];
                    if (text2 == null || text2.isBlank() || (!text2.matches("\\d"))) {
                        line = strHolder + line;
                    }
                    try {
                        i++;
                        strHolder = "";
                        String s = line;
                        if (s.length() >= 3 && s.substring(s.length() - 3).equals("\"\"\"")) {
                            int index0 = s.lastIndexOf(",\"\"\"");
                            String substring = s.substring(index0 + 4, s.length() - 3);
                            FavoriteUsers = substring.split(",");
                        }
                        StringBuilder sb = new StringBuilder(s);
                        String[] s1 = s.split(",");
                        int cha1 = 0;
                        int cha2 = 0;
                        int cha3 = 0;
                        int cha4 = 0;
                        RecipeId = Integer.parseInt(s1[0]);
                        if (s1[1].contains("\"")) {
                            int index = sb.indexOf(",\"");
                            int index2 = sb.indexOf("\",", index + 2);
                            String substring = sb.substring(index + 2, index2);
                            sb.delete(index, index2 + 1);
                            Name = substring;
                            cha1 = -1;
                        } else Name = s1[1];
                        s1 = sb.toString().split(",");
                        AuthorId = Integer.parseInt(s1[2 + cha1]);
                        AuthorName = s1[3 + cha1];
                        CookTime = s1[4 + cha1];
                        PrepTime = s1[5 + cha1];
                        TotalTime = s1[6 + cha1];
                        if (CookTime.isEmpty() && !PrepTime.isEmpty() && !TotalTime.isEmpty()) {
                            CookTime = subtract(PrepTime, TotalTime);
                        }
                        DatePublished = s1[7 + cha1];
                        if (s1[8 + cha1].contains("\"")) {
                            int index = sb.indexOf(",\"");
                            int index2 = sb.indexOf("\",", index + 2);
                            String substring = sb.substring(index + 2, index2);
                            sb.delete(index, index2 + 1);
                            Description = substring;
                            cha2 = -1;
                        } else Description = s1[8 + cha1];
                        s1 = sb.toString().split(",");
                        RecipeCategory = s1[9 + cha1 + cha2];
                        if (s1[10 + cha1 + cha2].contains("\"c(")) {
                            int index = sb.indexOf(",\"c(");
                            int index2 = sb.indexOf(")\",", index + 3);
                            String substring = sb.substring(index + 4, index2);
                            sb.delete(index, index2 + 2);
                            Keywords = gouzao(Keywords, substring);
                            cha3 = -1;
                        } else if (s1[10 + cha1 + cha2].contains("\"\"\"")) {
                            int index = sb.indexOf(",\"\"\"");
                            int index2 = sb.indexOf("\"\"\",", index + 4);
                            String substring = sb.substring(index + 4, index2);
                            sb.delete(index, index2 + 3);
                            Keywords = gouzao(Keywords, substring);
                            cha3 = -1;
                        }
                        s1 = sb.toString().split(",");
                        if (s1[11 + cha1 + cha2 + cha3].contains("\"c(")) {
                            int index = sb.indexOf(",\"c(");
                            int index2 = sb.indexOf(")\",", index + 3);
                            String substring = sb.substring(index + 4, index2);
                            sb.delete(index, index2 + 2);
                            Ingredients = gouzao(Ingredients, substring);
                            cha4 = -1;
                        } else if (s1[11 + cha1 + cha2 + cha3].contains("\"\"\"")) {
                            int index = sb.indexOf(",\"\"\"");
                            int index2 = sb.indexOf("\"\"\",", index + 4);
                            String substring = sb.substring(index + 4, index2);
                            sb.delete(index, index2 + 3);
                            Ingredients = gouzao(Ingredients, substring);
                            cha4 = -1;
                        }
                        int cha = cha1 + cha2 + cha3 + cha4;
                        s1 = sb.toString().split(",", -1);
                        AggregatedRating = returnfloat(s1[12 + cha]);
                        ReviewCount = returnInt(s1[13 + cha]);
                        Content[0] = returnfloat(s1[14 + cha]);
                        Content[1] = returnfloat(s1[15 + cha]);
                        Content[2] = returnfloat(s1[16 + cha]);
                        Content[3] = returnfloat(s1[17 + cha]);
                        Content[4] = returnfloat(s1[18 + cha]);
                        Content[5] = returnfloat(s1[19 + cha]);
                        Content[6] = returnfloat(s1[20 + cha]);
                        Content[7] = returnfloat(s1[21 + cha]);
                        Content[8] = returnfloat(s1[22 + cha]);
                        RecipeServings = returnInt(s1[23 + cha]);
                        RecipeYield = returnfloat(s1[24 + cha]);
                        if (s1[25 + cha].contains("\"c(")) {
                            int index = sb.indexOf(",\"c(");
                            int index2 = sb.indexOf(")\",", index + 3);
                            String substring = sb.substring(index + 4, index2);
                            sb.delete(index, index2 + 2);
                            RecipeInstructions = gouzao(RecipeInstructions, substring);
                        } else if (s1[25 + cha].contains("\"\"\"")) {
                            int index = sb.indexOf(",\"\"\"");
                            int index2 = sb.indexOf("\"\"\",", index + 4);
                            String substring = sb.substring(index + 4, index2);
                            sb.delete(index, index2 + 3);
                            RecipeInstructions = gouzao(RecipeInstructions, substring);
                        }
                        lastRecipeId = RecipeId;
                        if (RecipeId != -1) {
                            String recipesLine = RecipeId + "," + escapeCsv(Name) + "," + (AuthorId != -1 ? String.valueOf(AuthorId) : "");
                            recipesWriter.write(recipesLine);
                            recipesWriter.newLine();
                            for (String fu : FavoriteUsers) {
                                if (fu == null || fu.equals("null") || fu.isEmpty()) continue;
                                String favLine = RecipeId + "," + fu;
                                favoriteWriter.write(favLine);
                                favoriteWriter.newLine();
                            }
                            int seqKw = 0;
                            for (String kw : Keywords) {
                                if (kw == null || kw.equals("null") || kw.isEmpty()) continue;
                                seqKw++;
                                String kwLine = RecipeId + "," + escapeCsv(kw) + "," + seqKw;
                                keywordsWriter.write(kwLine);
                                keywordsWriter.newLine();
                            }
                            int seqIngr = 0;
                            for (String ing : Ingredients) {
                                if (ing == null || ing.equals("null") || ing.isEmpty()) continue;
                                seqIngr++;
                                String ingLine = RecipeId + "," + escapeCsv(ing) + "," + seqIngr;
                                ingredientsWriter.write(ingLine);
                                ingredientsWriter.newLine();
                            }
                            StringBuilder nut = new StringBuilder();
                            nut.append(RecipeId);
                            for (int idx = 0; idx < 9; idx++) {
                                nut.append(",");
                                if (Content[idx] != -1) {
                                    nut.append(Content[idx]);
                                }
                            }
                            nutritionWriter.write(nut.toString());
                            nutritionWriter.newLine();
                            String descLine = RecipeId + "," + escapeCsv(Description) + "," + (RecipeServings != -1 ? String.valueOf(RecipeServings) : "") + "," + (RecipeYield != -1 ? String.valueOf(RecipeYield) : "") + "," + escapeCsv(RecipeCategory) + "," + escapeCsv(DatePublished) + "," + (AggregatedRating != -1 ? String.valueOf(AggregatedRating) : "") + "," + (ReviewCount != -1 ? String.valueOf(ReviewCount) : "");
                            descriptionsWriter.write(descLine);
                            descriptionsWriter.newLine();
                            int step = 0;
                            for (String ins : RecipeInstructions) {
                                if (ins == null || ins.equals("null") || ins.isEmpty()) continue;
                                step++;
                                String insLine =RecipeId + "," + step + "," + escapeCsv(ins);
                                instructionsWriter.write(insLine);
                                instructionsWriter.newLine();
                            }
                            String timesLine = RecipeId + "," + escapeCsv(CookTime) + "," + escapeCsv(PrepTime) + "," + escapeCsv(TotalTime);
                            timesWriter.write(timesLine);
                            timesWriter.newLine();
                        }
                        lineCount++;
                        if (lineCount % 100000 == 0) {
                            recipesWriter.flush();
                            favoriteWriter.flush();
                            keywordsWriter.flush();
                            ingredientsWriter.flush();
                            nutritionWriter.flush();
                            descriptionsWriter.flush();
                            instructionsWriter.flush();
                            timesWriter.flush();
                            conRecipes.commit();
                            conFavorite.commit();
                            conKeywords.commit();
                            conIngredients.commit();
                            conNutrition.commit();
                            conDescriptions.commit();
                            conInstructions.commit();
                            conTimes.commit();
                            System.out.println("已处理 review 行数: " + i);
                        }
                    } catch (Exception e) {
                        System.out.println("解析/写入 recipe 行时出错，原始行：");
                        System.out.println(line);
                        e.printStackTrace();
                    }
                }
                recipesWriter.flush();
                favoriteWriter.flush();
                keywordsWriter.flush();
                ingredientsWriter.flush();
                nutritionWriter.flush();
                descriptionsWriter.flush();
                instructionsWriter.flush();
                timesWriter.flush();
            }
            conRecipes.commit();
            conFavorite.commit();
            conKeywords.commit();
            conIngredients.commit();
            conNutrition.commit();
            conDescriptions.commit();
            conInstructions.commit();
            conTimes.commit();
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("COPY 导入 recipes 失败");
        }
    }
    private static void copyReviewsByCopy(String csvPath) {
        long start = System.currentTimeMillis();
        try (Connection conReviews = newConnection();
             Connection conLikes   = newConnection();
        ) {PGConnection pgReviews = toPG(conReviews);
            PGConnection pgLikes   = toPG(conLikes);
            String sqlReviews = "COPY REVIEWS(ReviewId, RecipeId, AuthorId, Rating, Review, DataSubmitted, DataModified) " + "FROM STDIN WITH (FORMAT csv)";
            String sqlLikes = "COPY USER_LIKES_REVIEWS(ReviewId, LikeReviewAuthor) " + "FROM STDIN WITH (FORMAT csv)";
            try (PGCopyOutputStream reviewsCopy = new PGCopyOutputStream(pgReviews, sqlReviews);
                 PGCopyOutputStream likesCopy   = new PGCopyOutputStream(pgLikes,   sqlLikes);
                 BufferedWriter reviewsWriter = new BufferedWriter(new OutputStreamWriter(reviewsCopy, StandardCharsets.UTF_8));
                 BufferedWriter likesWriter   = new BufferedWriter(new OutputStreamWriter(likesCopy,   StandardCharsets.UTF_8));
                 BufferedReader br = new BufferedReader(new FileReader(csvPath, StandardCharsets.UTF_8))
            ) {
                int i = 0;
                String line;
                String nextline = br.readLine();
                boolean isHeader = true;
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
                    Likes[0] = "null";
                    line = nextline;
                    nextline = br.readLine();
                    if (line == null) break;
                    if (isHeader) {
                        isHeader = false;
                        continue;
                    }
                    if (nextline != null) {
                        String text = nextline.split(",")[0];
                        if ((!text.matches("\\d+"))) {
                            strHolder = strHolder + line;
                            continue;
                        }
                        if (lastReviewId - Integer.parseInt(text) > 10 ||
                                Integer.parseInt(text) - lastReviewId > 10) {
                            strHolder = strHolder + line;
                            continue;
                        }
                    }
                    String text2 = line.split(",")[0];
                    if (text2 == null || text2.isBlank() || (!text2.matches("\\d"))) {
                        line = strHolder + line;
                    }
                    try {
                        i++;
                        strHolder = "";
                        String s = line;
                        if (s.length() >= 3 && s.substring(s.length() - 3).equals("\"\"\"")) {
                            int index0 = s.lastIndexOf(",\"\"\"");
                            String substring = s.substring(index0 + 4, s.length() - 3);
                            Likes = substring.split(",");
                        }
                        StringBuilder sb = new StringBuilder(s);
                        String[] s1 = sb.toString().split(",");
                        reviewId = Integer.parseInt(s1[0]);
                        recipeId = returnInt(s1[1]);
                        AuthorId = Integer.parseInt(s1[2]);
                        int cha = 0;
                        if (s1[3].contains("\"")) {
                            int index = sb.indexOf(",\"");
                            int index2 = sb.indexOf("\",", index + 2);
                            String substring = sb.substring(index + 2, index2);
                            sb.delete(index, index2 + 1);
                            AuthorName = substring;
                            cha--;
                        } else AuthorName = s1[3];
                        s1 = sb.toString().split(",");
                        Rating = Integer.parseInt(s1[4 + cha]);
                        if (s1[5 + cha].contains("\"")) {
                            int index = sb.indexOf(",\"");
                            int index2 = sb.indexOf("\",", index + 2);
                            String substring = sb.substring(index + 2, index2);
                            sb.delete(index, index2 + 1);
                            Review = substring;
                            cha--;
                        } else Review = s1[5 + cha];
                        s1 = sb.toString().split(",");
                        DateSubmitted = s1[6 + cha];
                        DateModified = s1[7 + cha];
                        lastReviewId = reviewId;
                        if (reviewId != -1) {
                            String reviewsLine = reviewId + "," + (recipeId != -1 ? String.valueOf(recipeId) : "") + "," + (AuthorId != -1 ? String.valueOf(AuthorId) : "") + "," + (Rating != -1 ? String.valueOf(Rating) : "") + "," + escapeCsv(Review) + "," + escapeCsv(DateSubmitted) + "," + escapeCsv(DateModified);
                            reviewsWriter.write(reviewsLine);
                            reviewsWriter.newLine();
                            for (String likeAuthor : Likes) {
                                if (likeAuthor == null || likeAuthor.equals("null") || likeAuthor.isEmpty()) continue;
                                String likeLine = reviewId + "," + likeAuthor;likesWriter.write(likeLine);likesWriter.newLine();
                            }
                        }
                        if (i % 100000 == 0) {
                            reviewsWriter.flush();
                            likesWriter.flush();
                            conReviews.commit();
                            conLikes.commit();
                            System.out.println("已处理 review 行数: " + i);
                        }
                    } catch (Exception e) {
                        System.out.println("解析/写入 review 行时出错，原始行：");
                        System.out.println(line);
                        e.printStackTrace();
                    }
                }
                reviewsWriter.flush();
                likesWriter.flush();
            }
            conReviews.commit();
            conLikes.commit();
            long end = System.currentTimeMillis();
            System.out.println("COPY 导入 reviews 相关表耗时: " + (end - start) + "ms");
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("COPY 导入 reviews 失败");
        }
    }
    private static Connection newConnection() throws SQLException {
        String url = "jdbc:postgresql://" + host + "/" + dbname;
        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", pwd);
        Connection c = DriverManager.getConnection(url, props);
        c.setAutoCommit(false);
        return c;
    }
    private static PGConnection toPG(Connection c) throws SQLException {
        return c.unwrap(PGConnection.class);
    }
    private static String escapeCsv(String s) {
        if (s == null) return "";
        boolean needQuote = s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r");
        String result = s.replace("\"", "\"\""); // 把 " 变成 ""
        if (needQuote) {
            return "\"" + result + "\"";
        } else {
            return result;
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
    }
    private static void addConstraintsAndIndexes() {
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
        } finally {
            closedatabase();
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
