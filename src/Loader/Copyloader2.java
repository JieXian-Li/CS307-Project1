package Loader;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * 主程序入口：建立数据库连接，清空并创建表结构，然后并行导入多个大CSV文件。
 * 使用三个线程分别处理user、recipe、review数据文件，通过PostgreSQL的COPY命令进行批量导入以提高性能:contentReference[oaicite:0]{index=0}。
 * 在所有文件导入完成后，添加必要的索引和外键约束。最后输出运行耗时统计。
 */
public class Copyloader2 {
    // 数据库连接参数
    private static String host = "localhost";
    private static String dbname = "lab";
    private static String user = "postgres";
    private static String pwd = "24680@Wyc";
    private static String port = "5432";
    // 全局数据库连接对象，仅用于主线程的建表和加约束步骤（导入线程各自使用独立连接）
    private static Connection con = null;

    public static void main(String[] args) throws Exception {
        long start = System.currentTimeMillis();
        String[] csvPaths = {
                "data/user.csv",
                "data/recipes.csv",
                "data/reviews.csv"
        };

        // 1. 打开数据库连接，删除旧表并创建导入用的表结构
        opendatabase();
        droptables();
        createtablesForLoad();
        con.commit();  // 提交表结构变更
        closedatabase();

        // 2. 并发导入三个CSV文件（用户、菜谱、评论），每个文件由独立线程处理
        long importStart = System.currentTimeMillis();
        Thread userThread = new Thread(() -> {
            try {
                long fileStart = System.currentTimeMillis();
                importUsers(csvPaths[0]);
                long fileEnd = System.currentTimeMillis();
                System.out.println("导入user文件消耗的时间是" + (fileEnd - fileStart) + "ms");
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        Thread recipeThread = new Thread(() -> {
            try {
                long fileStart = System.currentTimeMillis();
                importRecipes(csvPaths[1]);
                long fileEnd = System.currentTimeMillis();
                System.out.println("导入recipe文件消耗的时间是" + (fileEnd - fileStart) + "ms");
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        Thread reviewThread = new Thread(() -> {
            try {
                long fileStart = System.currentTimeMillis();
                importReviews(csvPaths[2]);
                long fileEnd = System.currentTimeMillis();
                System.out.println("导入review文件消耗的时间是" + (fileEnd - fileStart) + "ms");
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        // 启动线程
        userThread.start();
        recipeThread.start();
        reviewThread.start();
        // 等待三个导入线程全部完成
        userThread.join();
        recipeThread.join();
        reviewThread.join();
        long importEnd = System.currentTimeMillis();
        System.out.println("三个文件并发导入完成，总耗时" + (importEnd - importStart) + "ms");

        // 3. 添加索引和约束（如主键、外键），确保数据一致性
        opendatabase();
        addConstraintsAndIndexes();
        con.commit();  // 提交约束和索引的添加
        closedatabase();
        long constraintEnd = System.currentTimeMillis();
        System.out.println("添加索引和约束耗时" + (constraintEnd - importEnd) + "ms");

        long end = System.currentTimeMillis();
        System.out.println("全部操作完成，总消耗时间是" + (end - start) + "ms");
    }
    /**
     * 将用户数据从CSV文件导入数据库。
     * 读取user.csv的每条记录，解析出用户基本信息和关注/粉丝列表。
     * 使用CopyManager将数据批量写入主表USERS及子表USER_FOLLOWING和USER_FOLLOWERS。
     * 该方法在一个独立事务中执行导入，结束时提交事务。
     *
     * @param filePath user.csv文件路径
     */
    private static void importUsers(String filePath) throws SQLException, IOException {
        // 为当前导入创建新的数据库连接
        Connection conn = openConnection();
        org.postgresql.copy.CopyManager copyManager = new org.postgresql.copy.CopyManager((org.postgresql.core.BaseConnection) conn);

        // 构建COPY字符串（STDIN方式）用于批量插入
        String sqlUsers = "COPY users(AuthorId, AuthorName, Gender, Age, Followers, Following) FROM STDIN WITH CSV";
        String sqlFollowers = "COPY user_followers(AuthorId, FollowerId) FROM STDIN WITH CSV";
        String sqlFollowing = "COPY user_following(AuthorId, FollowingId) FROM STDIN WITH CSV";

        // 使用StringBuilder暂存要导入的CSV行数据
        StringBuilder usersData = new StringBuilder();
        StringBuilder followersData = new StringBuilder();
        StringBuilder followingData = new StringBuilder();

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            boolean isHeader = true;
            // 按行读取CSV文件内容
            while ((line = br.readLine()) != null) {
                if (isHeader) {
                    // 跳过表头行
                    isHeader = false;
                    continue;
                }
                // 初始化解析结果的变量
                int AuthorId = -1;
                String AuthorName = "";
                String Gender = "";
                int age = -1;
                int f1 = -1;  // Followers 数量
                int f2 = -1;  // Following 数量
                String[] followersId = new String[] { "null" };
                String[] followingsId = new String[] { "null" };

                // 解析CSV行，处理可能包含逗号的字段（例如用户名）
                StringBuilder sb = new StringBuilder(line);
                String[] fields = sb.toString().split(",", -1);
                AuthorId = Integer.parseInt(fields[0]);               // 用户ID
                int cha = 0;  // 由于双引号字段的移除导致的索引偏移修正值
                // 如果AuthorName字段包含引号，说明字段中含有逗号等特殊字符
                if (fields[1].contains("\"")) {
                    int idx1 = sb.indexOf(",\"");
                    int idx2 = sb.indexOf("\",", idx1 + 2);
                    String nameField = sb.substring(idx1 + 2, idx2);
                    sb.delete(idx1, idx2 + 1);  // 去除已经提取的字段连同引号
                    AuthorName = nameField;
                    cha--;  // 有引号字段，后续索引减1
                } else {
                    AuthorName = fields[1];
                }
                // 重新切分剩余字段
                fields = sb.toString().split(",", -1);
                Gender = fields[2 + cha];
                age = Integer.parseInt(fields[3 + cha]);
                f1 = Integer.parseInt(fields[4 + cha]);  // Followers计数
                f2 = Integer.parseInt(fields[5 + cha]);  // Following计数

                // 处理Followers列表字段（可能包含多个ID，用"""包围）
                if (fields[6 + cha].contains("\"\"\"")) {
                    int idx1 = sb.indexOf(",\"\"\"");
                    int idx2 = sb.indexOf("\"\"\",", idx1 + 4);
                    String ids = sb.substring(idx1 + 4, idx2);
                    sb.delete(idx1, idx2 + 3);  // 删除followers列表的整个字段部分
                    followersId = ids.split(",");  // 分割出多个Follower的AuthorId
                    cha--;  // 去除一个引号字段
                } else {
                    // 若没有followers列表，则将f1置0表示无粉丝
                    f1 = 0;
                }
                // 刷新字段数组
                fields = sb.toString().split(",", -1);
                // 处理Following列表字段
                if (fields[7 + cha].contains("\"\"\"")) {
                    int idx1 = sb.indexOf(",\"\"\"");
                    int idx2 = sb.indexOf("\"\"\"", idx1 + 4);
                    String ids = sb.substring(idx1 + 4, idx2);
                    sb.delete(idx1, idx2 + 2);
                    followingsId = ids.split(",");  // 分割出多个Following的AuthorId
                    cha--;
                } else {
                    // 若没有following列表，则f2置0表示无关注他人的用户
                    f2 = 0;
                }

                // 构造USERS表的一行CSV数据
                usersData.append(AuthorId).append(',');
                usersData.append(AuthorName.isEmpty() ? "" : escapeCsv(AuthorName)).append(',');
                usersData.append(Gender.isEmpty() ? "" : escapeCsv(Gender)).append(',');
                usersData.append(age != -1 ? age : "").append(',');
                usersData.append(f1 != -1 ? f1 : "").append(',');
                usersData.append(f2 != -1 ? f2 : "").append('\n');
                // 构造USER_FOLLOWERS表的数据：每个Follower用户ID对应一行
                for (String fid : followersId) {
                    if ("null".equals(fid)) continue;  // 跳过无数据的占位符
                    followersData.append(AuthorId).append(',').append(fid).append('\n');
                }
                // 构造USER_FOLLOWING表的数据：每个Following用户ID对应一行
                for (String fid : followingsId) {
                    if ("null".equals(fid)) continue;
                    followingData.append(AuthorId).append(',').append(fid).append('\n');
                }
            }
        }
        // 使用CopyManager将所有累积的数据一次性导入到各表
        try {
            copyManager.copyIn(sqlUsers, new java.io.StringReader(usersData.toString()));
            copyManager.copyIn(sqlFollowers, new java.io.StringReader(followersData.toString()));
            copyManager.copyIn(sqlFollowing, new java.io.StringReader(followingData.toString()));
            conn.commit();  // 提交该文件的所有插入操作
        } catch (SQLException | IOException e) {
            conn.rollback();  // 发生错误时回滚事务
            throw e;
        } finally {
            conn.close();
        }
    }
    /**
     * 将菜谱数据从CSV文件导入数据库。
     * 解析recipes.csv每条记录，将菜谱基本信息和关联的关键字、配料、营养、说明、时间等拆分至多个表。
     * 利用CopyManager批量导入RECIPES主表及所有相关子表（RECIPE_FAVORITE、RECIPE_KEYWORDS、RECIPE_INGREDIENTS、RECIPE_NUTRITION、RECIPE_DESCRIPTIONS、RECIPE_INSTRUCTIONS、RECIPE_TIMES）。
     * 该方法在独立事务中完成所有插入后提交。
     *
     * @param filePath recipes.csv文件路径
     */
    private static void importRecipes(String filePath) throws SQLException, IOException {
        Connection conn = openConnection();
        org.postgresql.copy.CopyManager copyManager = new org.postgresql.copy.CopyManager((org.postgresql.core.BaseConnection) conn);

        String sqlRecipes      = "COPY recipes(RecipeId, Name, AuthorId) FROM STDIN WITH CSV";
        String sqlFavorite     = "COPY recipe_favorite(RecipeId, FavoriteUsers) FROM STDIN WITH CSV";
        String sqlKeywords     = "COPY recipe_keywords(RecipeId, Keyword, Sequence) FROM STDIN WITH CSV";
        String sqlIngredients  = "COPY recipe_ingredients(RecipeId, IngredientPart, Sequence) FROM STDIN WITH CSV";
        String sqlNutrition    = "COPY recipe_nutrition(RecipeId, Calories, FatContent, SaturatedFatContent, CholesterolContent, SodiumContent, CarbohydrateContent, FiberContent, SugarContent, ProteinContent) FROM STDIN WITH CSV";
        String sqlDescriptions = "COPY recipe_descriptions(RecipeId, Description, RecipeServings, RecipeYields, RecipeCategory, DataPublished, AggregatedRating, ReviewCount) FROM STDIN WITH CSV";
        String sqlInstructions = "COPY recipe_instructions(RecipeId, Step, RecipeInstrutions) FROM STDIN WITH CSV";
        String sqlTimes        = "COPY recipe_times(RecipeId, CookTime, PrepTime, TotalTime) FROM STDIN WITH CSV";

        StringBuilder recipesData      = new StringBuilder();
        StringBuilder favoriteData     = new StringBuilder();
        StringBuilder keywordsData     = new StringBuilder();
        StringBuilder ingredientsData  = new StringBuilder();
        StringBuilder nutritionData    = new StringBuilder();
        StringBuilder descriptionsData = new StringBuilder();
        StringBuilder instructionsData = new StringBuilder();
        StringBuilder timesData        = new StringBuilder();

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            String nextLine = br.readLine();
            String strHolder = "";        // 缓存前一行的残余部分（用于处理换行导致的字段拆分）
            boolean isHeader = true;
            int lastRecipeId = -1;
            // 使用循环，以nextLine是否为空来判断记录结束
            while (true) {
                line = nextLine;
                nextLine = br.readLine();
                if (line == null) break;      // 文件结束
                if (isHeader) {               // 跳过表头行
                    isHeader = false;
                    continue;
                }
                // 如果下一行的第一个字段不是纯数字，说明当前记录因为含换行而被拆开，累积当前行到strHolder并跳到下一行继续拼接
                if (nextLine != null) {
                    String firstFieldNext = nextLine.split(",")[0];
                    if (!firstFieldNext.matches("\\d+")) {
                        strHolder += line;
                        continue;
                    }
                    // 若出现相邻记录ID差异过大，也判断为换行导致的分割（这部分数据应该属于上一条记录）
                    if (lastRecipeId != -1 && Math.abs(Integer.parseInt(firstFieldNext) - lastRecipeId) > 5) {
                        strHolder += line;
                        continue;
                    }
                }
                // 如当前行的第一个字段为空或非数字，则将累积的前一部分拼接上来
                String firstField = line.split(",")[0];
                if (firstField.isBlank() || !firstField.matches("\\d+")) {
                    line = strHolder + line;
                }
                // 解析完整的菜谱记录行
                try {
                    String s = line;
                    // 检测最后字段是否有收藏用户列表（以"""结尾），如果有则提取FavoriteUsers列表
                    if (s.endsWith("\"\"\"")) {
                        int idx0 = s.lastIndexOf(",\"\"\"");
                        String favList = s.substring(idx0 + 4, s.length() - 3);
                        s = s.substring(0, idx0);  // 从行中移除收藏用户列表字段
                        // FavoriteUsers为多个用户ID的列表
                        // 将字符串按逗号分割成数组。如果没有收藏用户，该数组将保持初始的 {"null"}
                        String[] favArray = favList.isEmpty() ? new String[]{"null"} : favList.split(",");
                        // 将收藏用户列表数据加入recipe_favorite输出
                        for (String favUser : favArray) {
                            if ("null".equals(favUser)) continue;
                            favoriteData.append(lastRecipeId == -1 ? "" : lastRecipeId).append(',').append(favUser).append('\n');
                        }
                    }

                    // 用StringBuilder来辅助处理包含逗号的字段
                    StringBuilder sb = new StringBuilder(s);
                    String[] fields = s.split(",");
                    int cha1 = 0, cha2 = 0, cha3 = 0, cha4 = 0;  // 用于索引校正的偏移量
                    int RecipeId = Integer.parseInt(fields[0]);
                    // 处理Name字段中的引号
                    if (fields[1].contains("\"")) {
                        int idx1 = sb.indexOf(",\"");
                        int idx2 = sb.indexOf("\",", idx1 + 2);
                        String nameField = sb.substring(idx1 + 2, idx2);
                        sb.delete(idx1, idx2 + 1);
                        fields[1] = nameField;
                        cha1 = -1;
                    }
                    fields = sb.toString().split(",", -1);
                    String Name = fields[1];  // 菜谱名称
                    int AuthorId = Integer.parseInt(fields[2 + cha1]);
                    String AuthorName = fields[3 + cha1];
                    String CookTime = fields[4 + cha1];
                    String PrepTime = fields[5 + cha1];
                    String TotalTime = fields[6 + cha1];
                    // 如果缺少CookTime且提供了PrepTime和TotalTime，则根据二者计算CookTime
                    if (CookTime.isEmpty() && !PrepTime.isEmpty() && !TotalTime.isEmpty()) {
                        CookTime = subtract(PrepTime, TotalTime);
                    }
                    String DatePublished = fields[7 + cha1];
                    // 处理Description字段中的引号
                    if (fields[8 + cha1].contains("\"")) {
                        int idx1 = sb.indexOf(",\"");
                        int idx2 = sb.indexOf("\",", idx1 + 2);
                        String descField = sb.substring(idx1 + 2, idx2);
                        sb.delete(idx1, idx2 + 1);
                        fields[8 + cha1] = descField;
                        cha2 = -1;
                    }
                    fields = sb.toString().split(",", -1);
                    String Description = fields[8 + cha1];  // 描述
                    String RecipeCategory = fields[9 + cha1 + cha2];
                    // 处理Keywords列表字段
                    if (fields[10 + cha1 + cha2].contains("\"c(")) {  // 关键词列表格式包含c( )
                        int idx1 = sb.indexOf(",\"c(");
                        int idx2 = sb.indexOf(")\",", idx1 + 3);
                        String keywordsField = sb.substring(idx1 + 4, idx2);
                        sb.delete(idx1, idx2 + 2);
                        // 将关键词字段按规定的分隔符拆分成数组
                        String[] kwArray = keywordsField.isEmpty() ? new String[]{"null"} : keywordsField.split("\"\", \"\"");
                        // 清洗掉开头和末尾多余的引号
                        if (kwArray.length > 0) {
                            kwArray[0] = kwArray[0].replaceFirst("^\"\"", "");
                            kwArray[kwArray.length - 1] = kwArray[kwArray.length - 1].replaceFirst("\"\"$", "");
                        }
                        // 添加到Keywords输出
                        int seq = 0;
                        for (String kw : kwArray) {
                            if ("null".equals(kw) || kw.isEmpty()) continue;
                            seq++;
                            keywordsData.append(RecipeId).append(',').append(escapeCsv(kw)).append(',').append(seq).append('\n');
                        }
                        cha3 = -1;
                    } else if (fields[10 + cha1 + cha2].contains("\"\"\"")) {  // 关键词列表格式包含"""
                        int idx1 = sb.indexOf(",\"\"\"");
                        int idx2 = sb.indexOf("\"\"\",", idx1 + 4);
                        String keywordsField = sb.substring(idx1 + 4, idx2);
                        sb.delete(idx1, idx2 + 3);
                        // 将"""内的内容按逗号分割
                        String[] kwArray = keywordsField.split(",");
                        int seq = 0;
                        for (String kw : kwArray) {
                            if ("null".equals(kw) || kw.isEmpty()) continue;
                            seq++;
                            keywordsData.append(RecipeId).append(',').append(escapeCsv(kw)).append(',').append(seq).append('\n');
                        }
                        cha3 = -1;
                    }
                    fields = sb.toString().split(",", -1);
                    // 处理Ingredients列表字段，逻辑类似关键词
                    if (fields[11 + cha1 + cha2 + cha3].contains("\"c(")) {
                        int idx1 = sb.indexOf(",\"c(");
                        int idx2 = sb.indexOf(")\",", idx1 + 3);
                        String ingField = sb.substring(idx1 + 4, idx2);
                        sb.delete(idx1, idx2 + 2);
                        String[] ingArray = ingField.isEmpty() ? new String[]{"null"} : ingField.split("\"\", \"\"");
                        if (ingArray.length > 0) {
                            ingArray[0] = ingArray[0].replaceFirst("^\"\"", "");
                            ingArray[ingArray.length - 1] = ingArray[ingArray.length - 1].replaceFirst("\"\"$", "");
                        }
                        int seq = 0;
                        for (String ing : ingArray) {
                            if ("null".equals(ing) || ing.isEmpty()) continue;
                            seq++;
                            ingredientsData.append(RecipeId).append(',').append(escapeCsv(ing)).append(',').append(seq).append('\n');
                        }
                        cha4 = -1;
                    } else if (fields[11 + cha1 + cha2 + cha3].contains("\"\"\"")) {
                        int idx1 = sb.indexOf(",\"\"\"");
                        int idx2 = sb.indexOf("\"\"\",", idx1 + 4);
                        String ingField = sb.substring(idx1 + 4, idx2);
                        sb.delete(idx1, idx2 + 3);
                        String[] ingArray = ingField.split(",");
                        int seq = 0;
                        for (String ing : ingArray) {
                            if ("null".equals(ing) || ing.isEmpty()) continue;
                            seq++;
                            ingredientsData.append(RecipeId).append(',').append(escapeCsv(ing)).append(',').append(seq).append('\n');
                        }
                        cha4 = -1;
                    }
                    int cha = cha1 + cha2 + cha3 + cha4;
                    fields = sb.toString().split(",", -1);
                    // 提取数值和其余简单字段
                    float AggregatedRating = parseFloatOrNegative(fields[12 + cha]);
                    int ReviewCount = parseIntOrNegative(fields[13 + cha]);
                    float[] Content = new float[9];
                    for (int j = 0; j < 9; j++) {
                        Content[j] = parseFloatOrNegative(fields[14 + cha + j]);
                    }
                    int RecipeServings = parseIntOrNegative(fields[23 + cha]);
                    float RecipeYield = parseFloatOrNegative(fields[24 + cha]);
                    // 处理RecipeInstructions列表字段
                    String[] InstructionsArray = new String[] { "null" };
                    if (fields.length > 25 + cha) {
                        if (fields[25 + cha].contains("\"c(")) {
                            int idx1 = sb.indexOf(",\"c(");
                            int idx2 = sb.indexOf(")\",", idx1 + 3);
                            String instrField = sb.substring(idx1 + 4, idx2);
                            sb.delete(idx1, idx2 + 2);
                            // 将c()格式的指令列表解析成数组
                            InstructionsArray = instrField.isEmpty() ? new String[]{"null"} : instrField.split("\"\", \"\"");
                            if (InstructionsArray.length > 0) {
                                InstructionsArray[0] = InstructionsArray[0].replaceFirst("^\"\"", "");
                                InstructionsArray[InstructionsArray.length - 1] = InstructionsArray[InstructionsArray.length - 1].replaceFirst("\"\"$", "");
                            }
                        } else if (fields[25 + cha].contains("\"\"\"")) {
                            int idx1 = sb.indexOf(",\"\"\"");
                            int idx2 = sb.indexOf("\"\"\"", idx1 + 4);
                            String instrField = sb.substring(idx1 + 4, idx2);
                            sb.delete(idx1, idx2 + 3);
                            InstructionsArray = instrField.split(",");
                        }
                    }
                    // 将解析出的数据追加到各自表的StringBuilder
                    // RECIPES主表 (RecipeId, Name, AuthorId)
                    recipesData.append(RecipeId).append(',');
                    recipesData.append(Name.isEmpty() ? "" : escapeCsv(Name)).append(',');
                    recipesData.append(AuthorId != -1 ? AuthorId : "").append('\n');
                    // RECIPE_FAVORITE表数据在前面已经处理（FavoriteUsers列表解析时直接追加）
                    // RECIPE_KEYWORDS表数据在解析时已经追加
                    // RECIPE_INGREDIENTS表数据在解析时已经追加
                    // RECIPE_NUTRITION表，每个菜谱一行
                    nutritionData.append(RecipeId);
                    for (int j = 0; j < 9; j++) {
                        nutritionData.append(',');
                        nutritionData.append(Content[j] != -1 ? Content[j] : "");
                    }
                    nutritionData.append('\n');
                    // RECIPE_DESCRIPTIONS表，每个菜谱一行
                    descriptionsData.append(RecipeId).append(',');
                    descriptionsData.append(Description.isEmpty() ? "" : escapeCsv(Description)).append(',');
                    descriptionsData.append(RecipeServings != -1 ? RecipeServings : "").append(',');
                    descriptionsData.append(RecipeYield != -1 ? RecipeYield : "").append(',');
                    descriptionsData.append(RecipeCategory.isEmpty() ? "" : escapeCsv(RecipeCategory)).append(',');
                    descriptionsData.append(DatePublished.isEmpty() ? "" : escapeCsv(DatePublished)).append(',');
                    descriptionsData.append(AggregatedRating != -1 ? AggregatedRating : "").append(',');
                    descriptionsData.append(ReviewCount != -1 ? ReviewCount : "").append('\n');
                    // RECIPE_INSTRUCTIONS表，每个菜谱可能有多行（每条指令一行）
                    int step = 0;
                    for (String instr : InstructionsArray) {
                        if ("null".equals(instr) || instr.isEmpty()) continue;
                        step++;
                        instructionsData.append(RecipeId).append(',').append(step).append(',');
                        instructionsData.append(escapeCsv(instr)).append('\n');
                    }
                    // RECIPE_TIMES表，每个菜谱一行
                    timesData.append(RecipeId).append(',');
                    timesData.append(CookTime.isEmpty() ? "" : escapeCsv(CookTime)).append(',');
                    timesData.append(PrepTime.isEmpty() ? "" : escapeCsv(PrepTime)).append(',');
                    timesData.append(TotalTime.isEmpty() ? "" : escapeCsv(TotalTime)).append('\n');

                    lastRecipeId = RecipeId;
                    strHolder = "";  // 清空残余缓存
                } catch (Exception e) {
                    // 打印当前出错的行进行调试
                    System.err.println("解析菜谱记录时出错: " + line);
                    System.err.println(e.getMessage());
                }
            }
        }
        // 将所有累积的菜谱数据批量写入数据库
        try {
            copyManager.copyIn(sqlRecipes,      new java.io.StringReader(recipesData.toString()));
            copyManager.copyIn(sqlFavorite,     new java.io.StringReader(favoriteData.toString()));
            copyManager.copyIn(sqlKeywords,     new java.io.StringReader(keywordsData.toString()));
            copyManager.copyIn(sqlIngredients,  new java.io.StringReader(ingredientsData.toString()));
            copyManager.copyIn(sqlNutrition,    new java.io.StringReader(nutritionData.toString()));
            copyManager.copyIn(sqlDescriptions, new java.io.StringReader(descriptionsData.toString()));
            copyManager.copyIn(sqlInstructions, new java.io.StringReader(instructionsData.toString()));
            copyManager.copyIn(sqlTimes,        new java.io.StringReader(timesData.toString()));
            conn.commit();
        } catch (SQLException | IOException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.close();
        }
    }

    /**
     * 将评论数据从CSV文件导入数据库。
     * 解析reviews.csv每条记录，包括评论主体和点赞该评论的用户列表。
     * 使用CopyManager批量导入REVIEWS主表和USER_LIKES_REVIEWS子表。
     * 整个过程在一个事务中完成并提交。
     *
     * @param filePath reviews.csv文件路径
     */
    private static void importReviews(String filePath) throws SQLException, IOException {
        Connection conn = openConnection();
        org.postgresql.copy.CopyManager copyManager = new org.postgresql.copy.CopyManager((org.postgresql.core.BaseConnection) conn);

        String sqlReviews = "COPY reviews(ReviewId, RecipeId, AuthorId, Rating, Review, DataSubmitted, DataModified) FROM STDIN WITH CSV";
        String sqlLikes   = "COPY user_likes_reviews(ReviewId, LikeReviewAuthor) FROM STDIN WITH CSV";

        StringBuilder reviewsData = new StringBuilder();
        StringBuilder likesData   = new StringBuilder();

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            String nextLine = br.readLine();
            boolean isHeader = true;
            String strHolder = "";
            int lastReviewId = -1;
            // 循环读取，考虑评论文本中可能存在换行符，将多行拼接成一条完整记录
            while (true) {
                line = nextLine;
                nextLine = br.readLine();
                if (line == null) break;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                // 如果下一行不存在或其首字段不是数字，则当前评论仍未结束，累积本行
                if (nextLine != null) {
                    String firstFieldNext = nextLine.split(",")[0];
                    if (!firstFieldNext.matches("\\d+")) {
                        strHolder += line;
                        continue;
                    }
                    // 利用ReviewId的跳变判断换行：如相邻ID差值过大，视为上一条Review尚未结束
                    if (lastReviewId != -1 && Math.abs(Integer.parseInt(firstFieldNext) - lastReviewId) > 10) {
                        strHolder += line;
                        continue;
                    }
                }
                // 如当前行的ID字段不合法，则拼接之前累积的部分
                String firstField = line.split(",")[0];
                if (firstField.isBlank() || !firstField.matches("\\d+")) {
                    line = strHolder + line;
                }
                // 解析完整的评论记录行
                try {
                    String s = line;
                    // 检查是否有点赞用户列表字段（以"""结束）
                    String[] likesArray = new String[] { "null" };
                    if (s.endsWith("\"\"\"")) {
                        int idx0 = s.lastIndexOf(",\"\"\"");
                        String likesField = s.substring(idx0 + 4, s.length() - 3);
                        s = s.substring(0, idx0);  // 从行中移除Likes列表部分
                        likesArray = likesField.isEmpty() ? new String[]{"null"} : likesField.split(",");
                    }
                    StringBuilder sb = new StringBuilder(s);
                    String[] fields = sb.toString().split(",");
                    int reviewId = Integer.parseInt(fields[0]);
                    int recipeId = parseIntOrNegative(fields[1]);
                    int authorId = Integer.parseInt(fields[2]);
                    int cha = 0;
                    // 处理AuthorName可能的引号
                    String authorName;
                    if (fields[3].contains("\"")) {
                        int idx1 = sb.indexOf(",\"");
                        int idx2 = sb.indexOf("\",", idx1 + 2);
                        authorName = sb.substring(idx1 + 2, idx2);
                        sb.delete(idx1, idx2 + 1);
                        cha--;
                    } else {
                        authorName = fields[3];
                    }
                    fields = sb.toString().split(",");
                    int rating = Integer.parseInt(fields[4 + cha]);
                    // 处理Review文本中的引号
                    String reviewText;
                    if (fields[5 + cha].contains("\"")) {
                        int idx1 = sb.indexOf(",\"");
                        int idx2 = sb.indexOf("\",", idx1 + 2);
                        reviewText = sb.substring(idx1 + 2, idx2);
                        sb.delete(idx1, idx2 + 1);
                        cha--;
                    } else {
                        reviewText = fields[5 + cha];
                    }
                    fields = sb.toString().split(",");
                    String dateSubmitted = fields[6 + cha];
                    String dateModified = fields[7 + cha];

                    // 构造REVIEWS表CSV行数据
                    reviewsData.append(reviewId).append(',');
                    reviewsData.append(recipeId != -1 ? recipeId : "").append(',');
                    reviewsData.append(authorId).append(',');
                    reviewsData.append(rating != -1 ? rating : "").append(',');
                    reviewsData.append(reviewText.isEmpty() ? "" : escapeCsv(reviewText)).append(',');
                    reviewsData.append(dateSubmitted.isEmpty() ? "" : escapeCsv(dateSubmitted)).append(',');
                    reviewsData.append(dateModified.isEmpty() ? "" : escapeCsv(dateModified)).append('\n');
                    // 构造USER_LIKES_REVIEWS表数据：每个点赞用户一行
                    for (String likeUser : likesArray) {
                        if ("null".equals(likeUser)) continue;
                        likesData.append(reviewId).append(',').append(likeUser).append('\n');
                    }
                    lastReviewId = reviewId;
                    strHolder = "";
                } catch (Exception e) {
                    System.err.println("解析评论记录时出错: " + line);
                    System.err.println(e.getMessage());
                }
            }
        }
        // 批量写入REVIEWS和USER_LIKES_REVIEWS表
        try {
            copyManager.copyIn(sqlReviews, new java.io.StringReader(reviewsData.toString()));
            copyManager.copyIn(sqlLikes,   new java.io.StringReader(likesData.toString()));
            conn.commit();
        } catch (SQLException | IOException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.close();
        }
    }
    /**
     * 在数据导入完成后，为各个表添加主键、外键约束以及必要的检查约束和索引。
     * 确保数据一致性并恢复原始系统的表结构要求。
     * 本方法假定在调用前已经建立数据库连接（con）并处于可用状态。
     */
    private static void addConstraintsAndIndexes() {
        try (Statement stmt = con.createStatement()) {
            // USERS表约束
            stmt.executeUpdate("ALTER TABLE users ADD CONSTRAINT users_pkey PRIMARY KEY (authorid)");
            stmt.executeUpdate("ALTER TABLE users ADD CONSTRAINT users_age_nonneg CHECK (age >= 0)");
            // USER_FOLLOWING表约束
            stmt.executeUpdate("ALTER TABLE user_following ADD CONSTRAINT user_following_pkey PRIMARY KEY (authorid, followingid)");
            stmt.executeUpdate("ALTER TABLE user_following ADD CONSTRAINT user_following_author_fk FOREIGN KEY (authorid) REFERENCES users(authorid) DEFERRABLE INITIALLY DEFERRED");
            stmt.executeUpdate("ALTER TABLE user_following ADD CONSTRAINT user_following_follow_fk FOREIGN KEY (followingid) REFERENCES users(authorid) DEFERRABLE INITIALLY DEFERRED");
            // USER_FOLLOWERS表约束
            stmt.executeUpdate("ALTER TABLE user_followers ADD CONSTRAINT user_followers_pkey PRIMARY KEY (authorid, followerid)");
            stmt.executeUpdate("ALTER TABLE user_followers ADD CONSTRAINT user_followers_author_fk FOREIGN KEY (authorid) REFERENCES users(authorid) DEFERRABLE INITIALLY DEFERRED");
            stmt.executeUpdate("ALTER TABLE user_followers ADD CONSTRAINT user_followers_follower_fk FOREIGN KEY (followerid) REFERENCES users(authorid) DEFERRABLE INITIALLY DEFERRED");
            // RECIPES表约束
            stmt.executeUpdate("ALTER TABLE recipes ADD CONSTRAINT recipes_pkey PRIMARY KEY (recipeid)");
            stmt.executeUpdate("ALTER TABLE recipes ADD CONSTRAINT recipes_author_fk FOREIGN KEY (authorid) REFERENCES users(authorid)");
            // RECIPE_FAVORITE表约束
            stmt.executeUpdate("ALTER TABLE recipe_favorite ADD CONSTRAINT recipe_favorite_pkey PRIMARY KEY (recipeid, favoriteusers)");
            stmt.executeUpdate("ALTER TABLE recipe_favorite ADD CONSTRAINT recipe_favorite_recipe_fk FOREIGN KEY (recipeid) REFERENCES recipes(recipeid)");
            stmt.executeUpdate("ALTER TABLE recipe_favorite ADD CONSTRAINT recipe_favorite_user_fk FOREIGN KEY (favoriteusers) REFERENCES users(authorid)");
            // RECIPE_KEYWORDS表约束
            stmt.executeUpdate("ALTER TABLE recipe_keywords ADD CONSTRAINT recipe_keywords_pkey PRIMARY KEY (recipeid, sequence)");
            stmt.executeUpdate("ALTER TABLE recipe_keywords ADD CONSTRAINT recipe_keywords_recipe_fk FOREIGN KEY (recipeid) REFERENCES recipes(recipeid)");
            // RECIPE_INGREDIENTS表约束
            stmt.executeUpdate("ALTER TABLE recipe_ingredients ADD CONSTRAINT recipe_ingredients_pkey PRIMARY KEY (recipeid, sequence)");
            stmt.executeUpdate("ALTER TABLE recipe_ingredients ADD CONSTRAINT recipe_ingredients_recipe_fk FOREIGN KEY (recipeid) REFERENCES recipes(recipeid)");
            // RECIPE_NUTRITION表约束
            stmt.executeUpdate("ALTER TABLE recipe_nutrition ADD CONSTRAINT recipe_nutrition_pkey PRIMARY KEY (recipeid)");
            stmt.executeUpdate("ALTER TABLE recipe_nutrition ADD CONSTRAINT recipe_nutrition_recipe_fk FOREIGN KEY (recipeid) REFERENCES recipes(recipeid)");
            // RECIPE_DESCRIPTIONS表约束
            stmt.executeUpdate("ALTER TABLE recipe_descriptions ADD CONSTRAINT recipe_descriptions_pkey PRIMARY KEY (recipeid)");
            stmt.executeUpdate("ALTER TABLE recipe_descriptions ADD CONSTRAINT recipe_descriptions_recipe_fk FOREIGN KEY (recipeid) REFERENCES recipes(recipeid)");
            // RECIPE_INSTRUCTIONS表约束
            stmt.executeUpdate("ALTER TABLE recipe_instructions ADD CONSTRAINT recipe_instructions_pkey PRIMARY KEY (recipeid, step)");
            stmt.executeUpdate("ALTER TABLE recipe_instructions ADD CONSTRAINT recipe_instructions_recipe_fk FOREIGN KEY (recipeid) REFERENCES recipes(recipeid)");
            // RECIPE_TIMES表约束
            stmt.executeUpdate("ALTER TABLE recipe_times ADD CONSTRAINT recipe_times_pkey PRIMARY KEY (recipeid, totaltime)");
            stmt.executeUpdate("ALTER TABLE recipe_times ADD CONSTRAINT recipe_times_recipe_fk FOREIGN KEY (recipeid) REFERENCES recipes(recipeid)");
            // REVIEWS表约束
            stmt.executeUpdate("ALTER TABLE reviews ADD CONSTRAINT reviews_pkey PRIMARY KEY (reviewid)");
            stmt.executeUpdate("ALTER TABLE reviews ADD CONSTRAINT reviews_recipe_fk FOREIGN KEY (recipeid) REFERENCES recipes(recipeid)");
            stmt.executeUpdate("ALTER TABLE reviews ADD CONSTRAINT reviews_author_fk FOREIGN KEY (authorid) REFERENCES users(authorid)");
            // USER_LIKES_REVIEWS表约束
            stmt.executeUpdate("ALTER TABLE user_likes_reviews ADD CONSTRAINT user_likes_reviews_pkey PRIMARY KEY (reviewid, likereviewauthor)");
            stmt.executeUpdate("ALTER TABLE user_likes_reviews ADD CONSTRAINT user_likes_reviews_review_fk FOREIGN KEY (reviewid) REFERENCES reviews(reviewid) DEFERRABLE INITIALLY DEFERRED");
            stmt.executeUpdate("ALTER TABLE user_likes_reviews ADD CONSTRAINT user_likes_reviews_author_fk FOREIGN KEY (likereviewauthor) REFERENCES users(authorid)");
        } catch (SQLException e) {
            System.err.println("添加约束或索引时出错: " + e.getMessage());
        }
    }
    /**
     * 打开一个新的数据库连接。加载PostgreSQL驱动并连接到指定数据库。
     * @return 新的数据库连接 (已设置为非自动提交模式)
     */
    private static Connection openConnection() throws SQLException {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("未找到PostgreSQL驱动", e);
        }
        String url = "jdbc:postgresql://" + host + ":" + port + "/" + dbname;
        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", pwd);
        Connection newCon = DriverManager.getConnection(url, props);
        newCon.setAutoCommit(false);
        return newCon;
    }

    /**
     * 使用静态变量con打开数据库连接。仅用于主线程在约束添加等操作中使用。
     */
    private static void opendatabase() {
        try {
            con = openConnection();
        } catch (SQLException e) {
            System.err.println("数据库连接失败: " + e.getMessage());
            System.exit(1);
        }
    }

    /**
     * 关闭当前数据库连接，并释放相关资源。
     */
    private static void closedatabase() {
        if (con != null) {
            try {
                con.close();
            } catch (SQLException e) {
                System.err.println("关闭数据库连接出错: " + e.getMessage());
            }
            con = null;
        }
    }

    /**
     * 删除已存在的表，为重新导入准备空的数据库结构。
     * 按需删除所有主表和子表（使用CASCADE以同时删除依赖对象）。
     */
    private static void droptables() {
        try (Statement stmt = con.createStatement()) {
            stmt.executeUpdate("DROP TABLE IF EXISTS recipe_keywords CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS recipe_ingredients CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS recipe_nutrition CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS recipe_descriptions CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS recipe_favorite CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS recipe_times CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS reviews CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS recipes CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS users CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS user_likes_reviews CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS user_followers CASCADE");
            stmt.executeUpdate("DROP TABLE IF EXISTS user_following CASCADE");
        } catch (SQLException e) {
            System.err.println("删除旧表时失败: " + e.getMessage());
        }
    }

    /**
     * 创建导入用的表结构（不带任何约束）。
     * 定义与原始系统一致的表和字段，但暂不添加主键和外键，以加快数据导入速度。
     */
    private static void createtablesForLoad() {
        try (Statement stmt = con.createStatement()) {
            stmt.executeUpdate("CREATE TABLE users (AuthorId INTEGER, AuthorName VARCHAR, Gender VARCHAR, Age INTEGER, Followers INTEGER, Following INTEGER)");
            stmt.executeUpdate("CREATE TABLE user_following (AuthorId INTEGER, FollowingId INTEGER)");
            stmt.executeUpdate("CREATE TABLE user_followers (AuthorId INTEGER, FollowerId INTEGER)");
            stmt.executeUpdate("CREATE TABLE recipes (RecipeId INTEGER, Name VARCHAR, AuthorId INTEGER)");
            stmt.executeUpdate("CREATE TABLE recipe_favorite (RecipeId INTEGER, FavoriteUsers INTEGER)");
            stmt.executeUpdate("CREATE TABLE recipe_keywords (RecipeId INTEGER, KeyWord VARCHAR, Sequence INTEGER)");
            stmt.executeUpdate("CREATE TABLE recipe_ingredients (RecipeId INTEGER, IngredientPart VARCHAR, Sequence INTEGER)");
            stmt.executeUpdate("CREATE TABLE recipe_nutrition (RecipeId INTEGER, Calories NUMERIC, FatContent NUMERIC, SaturatedFatContent NUMERIC, CholesterolContent NUMERIC, SodiumContent NUMERIC, CarbohydrateContent NUMERIC, FiberContent NUMERIC, SugarContent NUMERIC, ProteinContent NUMERIC)");
            stmt.executeUpdate("CREATE TABLE recipe_descriptions (RecipeId INTEGER, Description VARCHAR, RecipeServings INTEGER, RecipeYields NUMERIC, RecipeCategory VARCHAR, DataPublished VARCHAR, AggregatedRating NUMERIC, ReviewCount NUMERIC)");
            stmt.executeUpdate("CREATE TABLE recipe_instructions (RecipeId INTEGER, Step INTEGER, RecipeInstrutions VARCHAR)");
            stmt.executeUpdate("CREATE TABLE recipe_times (RecipeId INTEGER, CookTime VARCHAR, PrepTime VARCHAR, TotalTime VARCHAR)");
            stmt.executeUpdate("CREATE TABLE reviews (ReviewId INTEGER, RecipeId INTEGER, AuthorId INTEGER, Rating NUMERIC, Review VARCHAR, DataSubmitted VARCHAR, DataModified VARCHAR)");
            stmt.executeUpdate("CREATE TABLE user_likes_reviews (ReviewId INTEGER, LikeReviewAuthor INTEGER)");
        } catch (SQLException e) {
            System.err.println("创建表结构时失败: " + e.getMessage());
        }
    }

    /**
     * 将CSV字段字符串按照CSV格式进行转义。
     * 如果字段中包含逗号、引号或换行，则增加双引号并按照CSV规则替换内部引号。
     * @param field 原始字段字符串
     * @return 转义后的字段表示（若field为空则返回空串以表示NULL）
     */
    private static String escapeCsv(String field) {
        if (field == null) {
            return "";
        }
        boolean needQuote = field.contains(",") || field.contains("\"") || field.contains("\n") || field.contains("\r");
        String result = field;
        if (field.contains("\"")) {
            // 将内部的双引号转义为两个双引号
            result = field.replace("\"", "\"\"");
        }
        if (needQuote) {
            result = "\"" + result + "\"";
        }
        return result;
    }

    /**
     * 尝试将字符串解析为整数。如果为空或格式错误返回-1。
     * 特别地，如果字符串以“.0”结尾（如CSV中带小数点），去掉尾部“.0”再解析。
     */
    private static int parseIntOrNegative(String s) {
        if (s == null || s.isEmpty()) {
            return -1;
        }
        try {
            if (s.endsWith(".0")) {
                s = s.substring(0, s.length() - 2);
            }
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * 尝试将字符串解析为浮点数。如果为空或格式错误返回-1。
     */
    private static float parseFloatOrNegative(String s) {
        if (s == null || s.isEmpty()) {
            return -1;
        }
        try {
            return Float.parseFloat(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * 根据两个持续时间字符串计算差值（TotalTime - PrepTime），结果返回为标准持续时间格式字符串。
     * 如果输入格式不正确或无法计算，则返回空字符串。
     */
    public static String subtract(String s1, String s2) {
        try {
            long sec1 = parseDurationToSeconds(s1);
            long sec2 = parseDurationToSeconds(s2);
            long diff = sec2 - sec1;
            return formatSecondsToDuration(diff);
        } catch (Exception e) {
            return "";
        }
    }

    // 以下两个方法用于辅助Subtract计算ISO 8601持续时间字符串

    private static long parseDurationToSeconds(String duration) {
        long weeks = 0, days = 0, hours = 0, minutes = 0, seconds = 0;
        boolean inTimePart = false;
        StringBuilder num = new StringBuilder();
        for (int i = 1; i < duration.length(); i++) {
            char c = duration.charAt(i);
            if (c == 'T') {
                inTimePart = true;
                continue;
            }
            if (Character.isDigit(c)) {
                num.append(c);
                continue;
            }
            if (num.length() == 0) continue;
            long value = Long.parseLong(num.toString());
            num.setLength(0);
            switch (c) {
                case 'W': weeks = value; break;
                case 'D': days = value; break;
                case 'H': hours = value; break;
                case 'M':
                    if (inTimePart) minutes = value;
                    else days = value * 30; // 不太可能遇到月，本例忽略
                    break;
                case 'S': seconds = value; break;
                default: break;
            }
        }
        long totalSeconds = 0;
        totalSeconds += weeks * 7L * 24 * 3600;
        totalSeconds += days * 24L * 3600;
        totalSeconds += hours * 3600L;
        totalSeconds += minutes * 60L;
        totalSeconds += seconds;
        return totalSeconds;
    }

    private static String formatSecondsToDuration(long totalSeconds) {
        if (totalSeconds == 0) {
            return "PT0S";
        }
        long weeks = totalSeconds / (7L * 24 * 3600);
        totalSeconds %= 7L * 24 * 3600;
        long days = totalSeconds / (24L * 3600);
        totalSeconds %= 24L * 3600;
        long hours = totalSeconds / 3600;
        totalSeconds %= 3600;
        long minutes = totalSeconds / 60;
        totalSeconds %= 60;
        long seconds = totalSeconds;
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