package Loader;//
import java.io.*;
import java.net.DatagramPacket;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.sql.*;//
import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.io.FileOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
public class cleanCsvGenerator {
    private static int count = 0;
    private static BufferedWriter usersCsv;
    private static BufferedWriter userFollowingCsv;
    private static BufferedWriter userFollowersCsv;
    private static BufferedWriter recipesCsv;
    private static BufferedWriter recipeFavoriteCsv;
    private static BufferedWriter recipeKeywordsCsv;
    private static BufferedWriter recipeIngredientsCsv;
    private static BufferedWriter recipeNutritionCsv;
    private static BufferedWriter recipeDescriptionsCsv;
    private static BufferedWriter recipeInstructionsCsv;
    private static BufferedWriter recipeTimesCsv;
    private static BufferedWriter reviewsCsv;
    private static BufferedWriter userLikesReviewsCsv;
    public static void main(String[] args) {
        long start = System.currentTimeMillis();
        String[] csvPaths = {
                "data/user.csv",
                "data/recipes.csv",
                "data/reviews.csv",
        };
        try {
            opencsvwriter();
            readofusers(csvPaths[0]);
            readofrecipes(csvPaths[1]);
            readofreviews(csvPaths[2]);
            closeCsvWriters();
        } catch (IOException e) {
            e.printStackTrace();
        }
        long end = System.currentTimeMillis();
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
                String line1 = returnis(AuthorId)+","+escapeCsv(AuthorName)+","+Gender+","+returnis(age)+","+returnis(f1)+","+returnis(f2);
                usersCsv.write(line1);
                usersCsv.newLine();
                for (String s2:followersId){
                    if (s2.equals("null")) continue;
                    String line2 = AuthorId+","+s2;
                    userFollowersCsv.write(line2);
                    userFollowersCsv.newLine();
                }
                for (String s2:followingsId){
                    if (s2.equals("null")) continue;
                    String line2 = AuthorId+","+s2;
                    userFollowingCsv.write(line2);
                    userFollowingCsv.newLine();
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
    }
    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains("\"") || value.contains(",") ||
                value.contains("\n") || value.contains("\r")) {
            value = value.replace("\"", "\"\"");  // " -> ""
            return "\"" + value + "\"";          // 外面再包一层 "
        }
        return value;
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
                    String line1 = returnis(reviewId)+","+returnis(recipeId)+","+returnis(AuthorId)+","+returnis(Rating)+","+escapeCsv(Review)+","+DateSubmitted+","+DateModified;
                    reviewsCsv.write(line1);
                    reviewsCsv.newLine();
                    for (String s2 :Likes){
                        if (s2.equals("null")) continue;
                        String line2 = reviewId+","+s2;
                        userLikesReviewsCsv.write(line2);
                        userLikesReviewsCsv.newLine();
                    }
                } catch (Exception e){
                    System.out.println("未知错误？？？？？？？");
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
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
                    String line1 = returnis(RecipeId)+","+escapeCsv(Name)+","+returnis(AuthorId);
                    recipesCsv.write(line1);
                    recipesCsv.newLine();
                    String line2 = returnis(RecipeId)+","+returnfs(Content[0])+","+returnfs(Content[1])+","+returnfs(Content[2])+","+returnfs(Content[3])+","+returnfs(Content[4])+","+returnfs(Content[5])+","+returnfs(Content[6])+","+returnfs(Content[7])+","+returnfs(Content[8]);
                    recipeNutritionCsv.write(line2);
                    recipeNutritionCsv.newLine();
                    String line3 = returnis(RecipeId)+","+escapeCsv(Description)+","+returnis(RecipeServings)+","+returnfs(RecipeYield)+","+RecipeCategory+","+DatePublished+","+returnfs(AggregatedRating)+","+returnis(ReviewCount);
                    recipeDescriptionsCsv.write(line3);
                    recipeDescriptionsCsv.newLine();
                    String line4 = returnis(RecipeId)+","+CookTime+","+PrepTime+","+TotalTime;
                    recipeTimesCsv.write(line4);
                    recipeTimesCsv.newLine();
                    int c = 0;
                    for (String s2:FavoriteUsers){
                        if (s2.equals("null"))continue;
                        String line5 = RecipeId+","+s2;
                        recipeFavoriteCsv.write(line5);
                        recipeFavoriteCsv.newLine();
                    }
                    for (String s2:Keywords){
                        if (s2.equals("null"))continue;
                        c++;
                        String line6 = RecipeId+","+escapeCsv(s2)+","+c;
                        recipeKeywordsCsv.write(line6);
                        recipeKeywordsCsv.newLine();
                    }
                    c = 0;
                    for (String s2:Ingredients){
                        if (s2.equals("null"))continue;
                        c++;
                        String line7 = RecipeId+","+escapeCsv(s2)+","+c;
                        recipeIngredientsCsv.write(line7);
                        recipeIngredientsCsv.newLine();
                    }
                    c= 0;
                    for (String s2:RecipeInstructions){
                        if (s2.equals("null"))continue;
                        c++;
                        String line8 = RecipeId+","+c+","+escapeCsv(s2);
                        recipeInstructionsCsv.write(line8);
                        recipeInstructionsCsv.newLine();
                    }
                } catch (Exception e){
                    System.out.println(line);
                    System.out.println(e);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading " + csvPaths + ": " + e.getMessage());
        }
    }
    private static String returnis(int i){
        if (i==-1) return "";
        else return String.valueOf(i);
    }
    private static String returnfs(float f){
        if (f==-1) return "";
        else return String.valueOf(f);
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
    private static void opencsvwriter() throws IOException {
        File dir = new File("cleandata");
        if (!dir.exists()) {
            dir.mkdirs();  //
        }
        usersCsv             = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "USERS.csv")),
                StandardCharsets.UTF_8));
        userFollowingCsv     = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "USER_FOLLOWING.csv")),
                StandardCharsets.UTF_8));
        userFollowersCsv     = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "USER_FOLLOWERS.csv")),
                StandardCharsets.UTF_8));
        recipesCsv           = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "RECIPES.csv")),
                StandardCharsets.UTF_8));
        recipeFavoriteCsv    = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "RECIPE_FAVORITE.csv")),
                StandardCharsets.UTF_8));
        recipeKeywordsCsv    = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "RECIPE_KEYWORDS.csv")),
                StandardCharsets.UTF_8));
        recipeIngredientsCsv = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "RECIPE_INGREDIENTS.csv")),
                StandardCharsets.UTF_8));
        recipeNutritionCsv   = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "RECIPE_NUTRITION.csv")),
                StandardCharsets.UTF_8));
        recipeDescriptionsCsv= new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "RECIPE_DESCRIPTIONS.csv")),
                StandardCharsets.UTF_8));
        recipeInstructionsCsv= new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "RECIPE_INSTRUCTIONS.csv")),
                StandardCharsets.UTF_8));
        recipeTimesCsv       = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "RECIPE_TIMES.csv")),
                StandardCharsets.UTF_8));
        reviewsCsv           = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "REVIEWS.csv")),
                StandardCharsets.UTF_8));
        userLikesReviewsCsv  = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(dir, "USER_LIKES_REVIEWS.csv")),
                StandardCharsets.UTF_8));
    }
    private static void closeCsvWriters() {
        try { if (usersCsv != null) usersCsv.close(); } catch (IOException ignored) {}
        try { if (userFollowingCsv != null) userFollowingCsv.close(); } catch (IOException ignored) {}
        try { if (userFollowersCsv != null) userFollowersCsv.close(); } catch (IOException ignored) {}
        try { if (recipesCsv != null) recipesCsv.close(); } catch (IOException ignored) {}
        try { if (recipeFavoriteCsv != null) recipeFavoriteCsv.close(); } catch (IOException ignored) {}
        try { if (recipeKeywordsCsv != null) recipeKeywordsCsv.close(); } catch (IOException ignored) {}
        try { if (recipeIngredientsCsv != null) recipeIngredientsCsv.close(); } catch (IOException ignored) {}
        try { if (recipeNutritionCsv != null) recipeNutritionCsv.close(); } catch (IOException ignored) {}
        try { if (recipeDescriptionsCsv != null) recipeDescriptionsCsv.close(); } catch (IOException ignored) {}
        try { if (recipeInstructionsCsv != null) recipeInstructionsCsv.close(); } catch (IOException ignored) {}
        try { if (recipeTimesCsv != null) recipeTimesCsv.close(); } catch (IOException ignored) {}
        try { if (reviewsCsv != null) reviewsCsv.close(); } catch (IOException ignored) {}
        try { if (userLikesReviewsCsv != null) userLikesReviewsCsv.close(); } catch (IOException ignored) {}
    }
}
