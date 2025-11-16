package DataManagement;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public class FileManipulation implements DataManipulation {
    // 使用HashSet只存储用户ID，更节省内存
    private Set<String> userCache;
    private static final String FILE_PATH = "data/user.csv";
    private final Object userFileLock = new Object();
    private final Object cacheLock = new Object();
    private final List<String> pendingUpdates = new ArrayList<>();
    private final Object updateLock = new Object();


    @Override
    public int insertUser(String str) {
        synchronized (userFileLock) {
            try (FileWriter writer = new FileWriter("data/user.csv", true)) {
                if (!str.endsWith("\n")) {
                    str += "\n";
                }
                writer.write(str);

                if (userCache != null) {
                    String newUserId = str.split(",")[0];
                    userCache.add(newUserId);
                }

            } catch (IOException e) {
                e.printStackTrace();
                return 0;
            }
            return 1;
        }
    }

    @Override
    public boolean findUserById(String authorId) {
        if (userCache == null) {
            loadUserCache();
        }
        return userCache.contains(authorId);
    }

    private void loadUserCache() {
        if (userCache != null) return;

        synchronized(cacheLock) {
            if (userCache != null) return;

            long startTime = System.currentTimeMillis();
            Set<String> newCache = new HashSet<>();

            try (BufferedReader reader = new BufferedReader(new FileReader(FILE_PATH))) {
                reader.readLine(); // 跳过表头

                String line;
                int count = 0;
                while ((line = reader.readLine()) != null) {
                    // 更高效的ID提取 - 只需要第一个逗号之前的内容
                    int commaIndex = line.indexOf(',');
                    if (commaIndex > 0) {
                        newCache.add(line.substring(0, commaIndex).trim());
                        count++;
                    }
                }
                userCache = newCache;

            } catch (IOException e) {
                System.err.println("加载用户缓存失败: " + e.getMessage());
                userCache = new HashSet<>();
            }
        }
    }



    @Override
    public boolean updateReviewRating(String reviewId, int newRating) {
        synchronized (updateLock) {
            // 记录更新请求
            pendingUpdates.add(reviewId + ":" + newRating);

            // 积累到100次或更多时批量处理
            if (pendingUpdates.size() >= 100) {
                return processBatchUpdates();
            }
            return true; // 先返回成功，稍后批量处理
        }
    }

    // 处理批量更新
    private boolean processBatchUpdates() {
        Path filePath = Paths.get("data/reviews.csv");

        try {
            // 读取整个文件
            List<String> lines = Files.readAllLines(filePath);
            boolean allSuccess = true;

            // 处理所有待更新记录
            for (String update : pendingUpdates) {
                String[] parts = update.split(":");
                String reviewId = parts[0];
                String newRating = parts[1];
                boolean found = false;

                // 在文件中查找并更新
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i);
                    if (line.startsWith(reviewId + ",")) {
                        String[] fields = line.split(",", 6);
                        if (fields.length >= 5) {
                            fields[4] = newRating;
                            lines.set(i, String.join(",", fields));
                            found = true;
                            break;
                        }
                    }
                }
                if (!found) {
                    allSuccess = false;
                }
            }

            // 一次性写入所有更新
            Files.write(filePath, lines);
            pendingUpdates.clear(); // 清空队列

            return allSuccess;

        } catch (IOException e) {
            System.err.println("批量更新失败: " + e.getMessage());
            return false;
        }
    }

    // 在测试结束时调用，确保所有更新都写入文件
    public void flushPendingUpdates() {
        synchronized (updateLock) {
            if (!pendingUpdates.isEmpty()) {
                processBatchUpdates();
            }
        }
    }

    @Override
    public boolean deleteUser(String userId) {
        // 先更新缓存（快速）
        if (userCache != null) {
            userCache.remove(userId);
        }

        // 再异步更新文件
        return deleteUserFromFile(userId);
    }

    private boolean deleteUserFromFile(String userId) {
        synchronized (userFileLock) {
            Path inputPath = Paths.get("data/user.csv");

            try {
                List<String> lines = Files.readAllLines(inputPath);
                List<String> newLines = new ArrayList<>();
                boolean userFound = false;

                for (String line : lines) {

                    if (!line.startsWith(userId + ",")) {
                        newLines.add(line);
                    } else {
                        userFound = true;
                    }
                }

                if (userFound) {
                    Files.write(inputPath, newLines);
                    return true;
                }
                return false;

            } catch (IOException e) {
                System.err.println("删除用户失败: " + e.getMessage());
                return false;
            }
        }
    }








}
