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
    private final Object reviewsLock = new Object();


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
        synchronized (reviewsLock) {
            Path filePath = Paths.get("data/reviews.csv");

            try {
                List<String> lines = Files.readAllLines(filePath);

                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i);
                    // 更高效的检查：先检查开头，避免不必要的split
                    if (line.startsWith(reviewId + ",")) {
                        String[] fields = line.split(",", 6); // 只分割前6个字段
                        if (fields.length >= 5) {
                            fields[4] = String.valueOf(newRating);
                            lines.set(i, String.join(",", fields));
                            Files.write(filePath, lines);
                            return true;
                        }
                        return false; // 字段不足，直接返回
                    }
                }
                return false;

            } catch (IOException e) {
                System.err.println("更新评价失败: " + e.getMessage());
                return false;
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
