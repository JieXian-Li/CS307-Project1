package DataManagement;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabaseManipulation implements DataManipulation {
    private Connection connection = null;
    private ResultSet resultSet;

    private String host = "localhost";
    private String dbname = "lab";
    private String user = "postgres";
    private String pwd = "24680@Wyc";
    private String port = "5432";


    private void getConnection() {
        try {
            Class.forName("org.postgresql.Driver");

        } catch (Exception e) {
            System.err.println("Cannot find the PostgreSQL driver. Check CLASSPATH.");
            System.exit(1);
        }

        try {
            String url = "jdbc:postgresql://" + host + ":" + port + "/" + dbname;
            connection = DriverManager.getConnection(url, user, pwd);

        } catch (SQLException e) {
            System.err.println("Database connection failed");
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                connection = null;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }


    @Override
    public int insertUser(String str) {
        getConnection();
        int result = 0;
        String userInfo[] = str.split(",");
        int authorId = Integer.parseInt(userInfo[0]);
        String authorName = userInfo[1];
        String gender = userInfo[2];
        int age = Integer.parseInt(userInfo[3]);
        int followers = Integer.parseInt(userInfo[4]);
        int following = Integer.parseInt(userInfo[5]);
        String[] mainParts = str.split("\"\"\"");
        // 解析粉丝用户ID列表 (格式: "123,321,122")
        List<Integer> followerUserIds = new ArrayList<>();
        if (followers != 0) {
            String[] follower = mainParts[1].split(",");
            for (String s : follower) {
                followerUserIds.add(Integer.parseInt(s));
            }
        }

        // 解析关注用户ID列表 (格式: "123,321,122")
        List<Integer> followingUserIds = new ArrayList<>();
        if (following != 0) {
            int followingIndex = followers != 0 ? 3 : 1;
            String[] followings = mainParts[followingIndex].split(",");
            for (String s : followings) {
                followingUserIds.add(Integer.parseInt(s));
            }
        }


        String sql1 = "INSERT INTO USERS (AuthorId, AuthorName, Gender, Age, Followers, Following) VALUES (?, ?, ?, ?, ?, ?)";
        String sql2 = "INSERT INTO USER_FOLLOWING (AuthorId, FollowingId) VALUES (?, ?)";
        String sql3 = "INSERT INTO USER_FOLLOWERS (AuthorId, FollowerId) VALUES (?, ?)";

        try {
            // 开启事务
            connection.setAutoCommit(false);

            // 1. 插入用户主表
            try (PreparedStatement pstmt1 = connection.prepareStatement(sql1)) {
                pstmt1.setInt(1, authorId);
                pstmt1.setString(2, authorName);
                pstmt1.setString(3, gender);
                pstmt1.setInt(4, age);
                pstmt1.setInt(5, followers);  // 粉丝数量
                pstmt1.setInt(6, following);  // 关注数量

                result = pstmt1.executeUpdate();
                System.out.println("插入用户主表成功，影响行数: " + result);
            }

            // 2. 插入关注关系 (该用户关注的人)
            if (following != 0) {
                try (PreparedStatement pstmt2 = connection.prepareStatement(sql2)) {
                    for (Integer followingId : followingUserIds) {
                        pstmt2.setInt(1, authorId);
                        pstmt2.setInt(2, followingId);
                        pstmt2.addBatch();
                    }
                    int[] batchResults = pstmt2.executeBatch();
                    System.out.println("插入关注关系成功，影响行数: " + batchResults.length);
                }
            }

            // 3. 插入粉丝关系 (关注该用户的人)
            if (followers != 0) {
                try (PreparedStatement pstmt3 = connection.prepareStatement(sql3)) {
                    for (Integer followerId : followerUserIds) {
                        pstmt3.setInt(1, authorId);      // 被关注者ID
                        pstmt3.setInt(2, followerId);    // 粉丝ID
                        pstmt3.addBatch();
                    }
                    int[] batchResults = pstmt3.executeBatch();
                    System.out.println("插入粉丝关系成功，影响行数: " + batchResults.length);
                }
            }

            // 提交事务
            connection.commit();
            System.out.println("所有用户数据插入成功！");

        } catch (SQLException e) {
            // 回滚事务
            try {
                connection.rollback();
                System.out.println("事务回滚！插入失败。");
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
            result = 0;
        } finally {
            // 恢复自动提交模式并关闭连接
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
            closeConnection();
        }
        return result;
    }

    @Override
    public String findUserById(String userId) {
        getConnection();
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT * FROM USERS WHERE AuthorId = ?";
        try {
            PreparedStatement preparedStatement = connection.prepareStatement(sql);
            preparedStatement.setInt(1, Integer.parseInt(userId));
            resultSet = preparedStatement.executeQuery();
            if (resultSet.next()) {
                // 拼接用户信息
                sb.append("用户ID: ").append(resultSet.getInt("AuthorId")).append("\n");
                sb.append("用户名: ").append(resultSet.getString("AuthorName")).append("\n");
                sb.append("性别: ").append(resultSet.getString("Gender")).append("\n");
                sb.append("年龄: ").append(resultSet.getInt("Age")).append("\n");
                sb.append("粉丝数: ").append(resultSet.getInt("Followers")).append("\n");
                sb.append("关注数: ").append(resultSet.getInt("Following")).append("\n");
            } else {
                sb.append("未找到用户ID: ").append(userId);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            sb.append("查询失败: ").append(e.getMessage());
        } finally {
            closeConnection();
        }
        return sb.toString();
    }

    @Override
    public boolean updateReviewRating(String reviewId, int newRating) {
        getConnection();
        boolean result = false;
        String sql = "UPDATE reviews SET rating = ? WHERE review_id = ?";

        try {
            PreparedStatement preparedStatement = connection.prepareStatement(sql);
            preparedStatement.setInt(1, newRating);
            preparedStatement.setString(2, reviewId);

            int rowsAffected = preparedStatement.executeUpdate();
            result = (rowsAffected > 0);

            if (result) {
                System.out.println("评价评分更新成功！评价ID: " + reviewId + ", 新评分: " + newRating);
            } else {
                System.out.println("未找到评价ID: " + reviewId);
            }
            preparedStatement.close();

        } catch (SQLException e) {
            e.printStackTrace();
            System.out.println("更新评价评分失败: " + e.getMessage());
        } finally {
            closeConnection();
        }

        return result;
    }

    @Override
    public boolean batchUpdateReviews(Map<String, Integer> updates) {
        if (updates == null || updates.isEmpty()) {
            System.out.println("错误: 更新数据不能为空");
            return false;
        }
        getConnection();
        boolean result = false;
        try {
            // 开启事务
            connection.setAutoCommit(false);

            String sql = "UPDATE reviews SET rating = ? WHERE review_id = ?";

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                int successCount = 0;
                int totalCount = 0;

                for (Map.Entry<String, Integer> entry : updates.entrySet()) {
                    String reviewId = entry.getKey();
                    int newRating = entry.getValue();

                    // 数据验证
                    if (newRating < 1 || newRating > 5) {
                        System.out.println("跳过无效评分: 评价ID " + reviewId + ", 评分 " + newRating);
                        continue;
                    }

                    pstmt.setInt(1, newRating);
                    pstmt.setString(2, reviewId);
                    pstmt.addBatch();
                    totalCount++;
                }

                if (totalCount > 0) {
                    int[] batchResults = pstmt.executeBatch();
                    connection.commit();

                    // 统计成功更新的数量
                    for (int rowsAffected : batchResults) {
                        if (rowsAffected > 0) {
                            successCount++;
                        }
                    }

                    result = (successCount > 0);
                    System.out.println(" 批量更新完成！");
                    System.out.println("   尝试更新: " + totalCount + " 条评价");
                    System.out.println("   成功更新: " + successCount + " 条评价");
                } else {
                    System.out.println(" 没有有效的更新数据");
                }
            }

        } catch (SQLException e) {
            // 回滚事务
            try {
                connection.rollback();
                System.out.println(" 事务回滚！批量更新失败");
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
            result = false;
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
            closeConnection();
        }

        return result;
    }

    @Override
    public boolean performanceTestBatchUpdate(int updateCount) {
        Map<String, Integer> batchUpdates = new HashMap<>();

        // 生成测试数据 - 使用实际可能存在的review_id范围
        for (int i = 0; i < updateCount; i++) {
            String reviewId = "" + ((int)(Math.random() * 3000) + 1);
            int newRating = (int)(Math.random() * 5) + 1;
            batchUpdates.put(reviewId, newRating);
        }

        return batchUpdateReviews(batchUpdates);
    }

    @Override
    public boolean deleteUser(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            System.out.println("错误: 用户ID不能为空");
            return false;
        }

        getConnection();
        boolean result = false;

        try {
            // 开启事务
            connection.setAutoCommit(false);

            int authorId = Integer.parseInt(userId);

            // 1. 先检查用户是否存在
            if (!userExists(authorId)) {
                System.out.println(" 用户不存在，ID: " + userId);
                return false;
            }

            // 2. 删除关注关系 (USER_FOLLOWING)
            int followingDeleted = deleteFollowingRelations(authorId);

            // 3. 删除粉丝关系 (USER_FOLLOWERS)
            int followersDeleted = deleteFollowerRelations(authorId);

            // 4. 删除用户主表 (USERS)
            int userDeleted = deleteUserMain(authorId);

            // 提交事务
            connection.commit();

            result = (userDeleted > 0);

            if (result) {
                System.out.println(" 用户删除成功！");
                System.out.println("   用户ID: " + userId);
                System.out.println("   删除关注关系: " + followingDeleted + " 条");
                System.out.println("   删除粉丝关系: " + followersDeleted + " 条");
                System.out.println("   删除用户记录: " + userDeleted + " 条");
            }

        } catch (SQLException e) {
            // 回滚事务
            try {
                connection.rollback();
                System.out.println(" 事务回滚！用户删除失败");
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
            result = false;
        } catch (NumberFormatException e) {
            System.out.println(" 用户ID格式错误: " + userId);
            result = false;
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
            closeConnection();
        }

        return result;
    }

    // 检查用户是否存在
    private boolean userExists(int authorId) throws SQLException {
        String sql = "SELECT AuthorId FROM USERS WHERE AuthorId = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, authorId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // 删除用户的关注关系 (该用户关注的人)
    private int deleteFollowingRelations(int authorId) throws SQLException {
        String sql = "DELETE FROM USER_FOLLOWING WHERE AuthorId = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, authorId);
            return pstmt.executeUpdate();
        }
    }

    // 删除用户的粉丝关系 (关注该用户的人)
    private int deleteFollowerRelations(int authorId) throws SQLException {
        String sql = "DELETE FROM USER_FOLLOWERS WHERE AuthorId = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, authorId);
            return pstmt.executeUpdate();
        }
    }

    // 删除用户主表记录
    private int deleteUserMain(int authorId) throws SQLException {
        String sql = "DELETE FROM USERS WHERE AuthorId = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, authorId);
            return pstmt.executeUpdate();
        }
    }
}