package DataManagement;
import java.io.*;
import java.util.HashMap;
import java.util.Map;


public class FileManipulation implements DataManipulation {
    private static Map<String, String> userCache = null;
    private static final String FILE_PATH = "resources/data/user.csv";
    @Override
    // 插入成功返回1，失败返回0
    public int insertUser(String str) {
        try (FileWriter writer = new FileWriter("resources/data/user.csv", true)) {
            if (!str.endsWith("\n")) {
                str += "\n";
            }
            writer.write(str);
        } catch (IOException e) {
            e.printStackTrace();
            return 0;
        }
        return 1;
    }
    @Override
    // 返回整个user的信息，已经优化
    public String findUserById(String authorId) {
        // 延迟加载缓存
        if (userCache == null) {
            loadUserCache();
        }

        // 从缓存中查找
        return userCache.getOrDefault(authorId, "User not found");
    }

    private synchronized void loadUserCache() {
        if (userCache != null) return; // 防止重复加载

        userCache = new HashMap<>();
        String line;

        try (BufferedReader reader = new BufferedReader(new FileReader(FILE_PATH))) {
            reader.readLine(); // 跳过表头
            while ((line = reader.readLine()) != null) {
                String[] columns = line.split(",");
                if (columns.length > 0 && !columns[0].trim().isEmpty()) {
                    userCache.put(columns[0].trim(), line);
                }
            }
            System.out.println("用户缓存加载完成，共 " + userCache.size() + " 条记录");
        } catch (IOException e) {
            System.err.println("加载用户缓存失败: " + e.getMessage());
            userCache = new HashMap<>(); // 避免后续空指针
        }
    }

    // 保持原有的单个更新方法
    @Override
    public boolean updateReviewRating(String reviewId, int newRating) {
        // 为了兼容性，包装成批量更新
        Map<String, Integer> updates = new HashMap<>();
        updates.put(reviewId, newRating);
        return batchUpdateReviews(updates);
    }

    // 添加批量更新方法
    public boolean batchUpdateReviews(Map<String, Integer> updates) {
        if (updates == null || updates.isEmpty()) {
            return false;
        }

        boolean updated = false;
        File inputFile = new File("resources/data/reviews_test.csv");
        File tempFile = new File("resources/data/reviews_temp.csv");

        try (BufferedReader reader = new BufferedReader(new FileReader(inputFile));
             BufferedWriter writer = new BufferedWriter(new FileWriter(tempFile))) {

            String line;
            // 读取并写入表头
            String header = reader.readLine();
            writer.write(header);
            writer.newLine();

            // 处理数据行
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",");
                if (fields.length > 4 && updates.containsKey(fields[0])) {
                    fields[4] = String.valueOf(updates.get(fields[0]));
                    updated = true;
                }

                writer.write(String.join(",", fields));
                writer.newLine();
            }

        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }

        if (updated) {
            return inputFile.delete() && tempFile.renameTo(inputFile);
        } else {
            tempFile.delete();
            return false;
        }
    }

    // 添加性能测试专用方法
    public boolean performanceTestBatchUpdate(int updateCount) {
        Map<String, Integer> batchUpdates = new HashMap<>();
        for (int i = 0; i < updateCount; i++) {
            String reviewId = "" + ((int)(Math.random() * 3000) + 1);
            int newRating = (int)(Math.random() * 5) + 1;
            batchUpdates.put(reviewId, newRating);
        }
        return batchUpdateReviews(batchUpdates);
    }



    // 删除指定用户
    public boolean deleteUser(String userId) {
        File inputFile = new File("resources/data/user.csv");
        File tempFile = new File("resources/data/user_temp.csv");

        boolean userFound = false;

        try (BufferedReader reader = new BufferedReader(new FileReader(inputFile));
             BufferedWriter writer = new BufferedWriter(new FileWriter(tempFile))) {

            String line;
            while ((line = reader.readLine()) != null) {
                // startWith代替split
                if (!line.startsWith(userId + ",")) {
                    writer.write(line);
                    writer.newLine();
                } else {
                    userFound = true;
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }

        if (userFound) {
            // 使用传统方式，避免文件占用问题
            if (inputFile.delete() && tempFile.renameTo(inputFile)) {
                return true;
            } else {
                // 如果重命名失败，尝试复制内容
                try {
                    java.nio.file.Files.copy(tempFile.toPath(), inputFile.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    tempFile.delete();
                    return true;
                } catch (IOException e) {
                    e.printStackTrace();
                    return false;
                }
            }
        } else {
            tempFile.delete();
            return false;
        }
    }




}
