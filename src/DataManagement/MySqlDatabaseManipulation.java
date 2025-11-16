package DataManagement;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MySqlDatabaseManipulation implements DataManipulation{
    private ResultSet resultSet;

    // MySQL 配置
    private String host = "localhost";
    private String dbname = "lab";
    private String user = "root";
    private String pwd = "123456";
    private String port = "3306";

    private Connection getConnection() {
        try {
            // 1. 修改驱动类名
            Class.forName("com.mysql.cj.jdbc.Driver");

            // 2. 修改 URL 前缀
            String url = "jdbc:mysql://" + host + ":" + port + "/" + dbname;

            // 3. 修改连接参数
            url += "?useSSL=false&serverTimezone=UTC&rewriteBatchedStatements=true" +
                    "&connectTimeout=30000&socketTimeout=60000" +
                    "&characterEncoding=utf8&useUnicode=true";

            System.out.println("🔗 创建新的 MySQL 数据库连接");
            return DriverManager.getConnection(url, user, pwd);

        } catch (ClassNotFoundException e) {
            System.err.println("❌ 找不到 MySQL JDBC 驱动: " + e.getMessage());
            return null;
        } catch (SQLException e) {
            System.err.println("❌ MySQL 数据库连接失败: " + e.getMessage());
            return null;
        } catch (Exception e) {
            System.err.println("❌ 未知错误: " + e.getMessage());
            return null;
        }
    }

    private void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.isClosed()) {
                    conn.close();
                    System.out.println("✅ 数据库连接已关闭");
                }
            } catch (SQLException e) {
                System.err.println("❌ 关闭连接时出错: " + e.getMessage());
            }
        }
    }

    @Override
    public int insertUser(String str) {
        Connection conn = getConnection();
        if (conn == null) {
            System.err.println(" 数据库连接失败");
            return 0;
        }

        int result = 0;

        try {
            // 解析用户数据
            String userInfo[] = str.split(",");
            int authorId = Integer.parseInt(userInfo[0]);
            String authorName = userInfo[1];
            String gender = userInfo[2];
            int age = Integer.parseInt(userInfo[3]);
            int followers = Integer.parseInt(userInfo[4]);
            int following = Integer.parseInt(userInfo[5]);

            String[] mainParts = str.split("\"\"\"");

            // 解析粉丝用户ID列表
            List<Integer> followerUserIds = new ArrayList<>();
            if (followers != 0 && mainParts.length > 1) {
                String[] follower = mainParts[1].split(",");
                for (String s : follower) {
                    if (!s.trim().isEmpty()) {
                        followerUserIds.add(Integer.parseInt(s.trim()));
                    }
                }
            }

            // 解析关注用户ID列表
            List<Integer> followingUserIds = new ArrayList<>();
            if (following != 0) {
                int followingIndex = followers != 0 ? 3 : 1;
                if (mainParts.length > followingIndex) {
                    String[] followings = mainParts[followingIndex].split(",");
                    for (String s : followings) {
                        if (!s.trim().isEmpty()) {
                            followingUserIds.add(Integer.parseInt(s.trim()));
                        }
                    }
                }
            }

            String sql1 = "INSERT INTO USERS (AuthorId, AuthorName, Gender, Age, Followers, Following) VALUES (?, ?, ?, ?, ?, ?)";
            String sql2 = "INSERT INTO USER_FOLLOWING (AuthorId, FollowingId) VALUES (?, ?)";
            String sql3 = "INSERT INTO USER_FOLLOWERS (AuthorId, FollowerId) VALUES (?, ?)";


            conn.setAutoCommit(false);

            // 1. 插入用户主表
            try (PreparedStatement pstmt1 = conn.prepareStatement(sql1)) {
                pstmt1.setInt(1, authorId);
                pstmt1.setString(2, authorName);
                pstmt1.setString(3, gender);
                pstmt1.setInt(4, age);
                pstmt1.setInt(5, followers);
                pstmt1.setInt(6, following);

                result = pstmt1.executeUpdate();
                System.out.println("✅ 插入用户主表成功，影响行数: " + result);
            }

            // 2. 插入关注关系 (该用户关注的人)
            if (following != 0 && !followingUserIds.isEmpty()) {
                try (PreparedStatement pstmt2 = conn.prepareStatement(sql2)) {
                    for (Integer followingId : followingUserIds) {
                        pstmt2.setInt(1, authorId);
                        pstmt2.setInt(2, followingId);
                        pstmt2.addBatch();
                    }
                    int[] batchResults = pstmt2.executeBatch();
                }
            }

            // 3. 插入粉丝关系 (关注该用户的人)
            if (followers != 0 && !followerUserIds.isEmpty()) {
                try (PreparedStatement pstmt3 = conn.prepareStatement(sql3)) {
                    for (Integer followerId : followerUserIds) {
                        pstmt3.setInt(1, authorId);
                        pstmt3.setInt(2, followerId);
                        pstmt3.addBatch();
                    }
                    int[] batchResults = pstmt3.executeBatch();
                }
            }

            // 提交事务
            conn.commit();
            System.out.println(" 所有用户数据插入成功！用户ID: " + authorId);
            result = 1;

        } catch (SQLException e) {
            // 回滚事务
            try {
                if (conn != null) {
                    conn.rollback();
                    System.out.println("🔄 事务回滚！插入失败。");
                }
            } catch (SQLException ex) {
                System.err.println(" 回滚失败: " + ex.getMessage());
            }
            System.err.println(" 插入用户失败: " + e.getMessage());
            e.printStackTrace();
            result = 0;
        } catch (Exception e) {
            System.err.println(" 解析用户数据失败: " + e.getMessage());
            e.printStackTrace();
            result = 0;
        } finally {
            // 恢复自动提交模式并关闭连接
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException e) {
                    System.err.println(" 恢复自动提交失败: " + e.getMessage());
                }
                closeConnection(conn);
            }
        }
        return result;
    }

    @Override
    public boolean findUserById(String userId) {
        Connection conn = getConnection();
        String sql = "SELECT 1 FROM USERS WHERE AuthorId = ?";
        try {
            PreparedStatement preparedStatement = conn.prepareStatement(sql);
            preparedStatement.setInt(1, Integer.parseInt(userId));
            resultSet = preparedStatement.executeQuery();

            // 如果查询有结果，返回true；否则返回false
            return resultSet.next();

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("查询用户失败: " + e.getMessage());
            return false;
        } catch (NumberFormatException e) {
            System.err.println("用户ID格式错误: " + userId);
            return false;
        } finally {
            closeConnection(conn);
        }
    }

    @Override
    public boolean updateReviewRating(String reviewId, int newRating) {
        Connection conn = getConnection();
        boolean result = false;
        String sql = "UPDATE REVIEWS SET Rating = ? WHERE ReviewId = ?";

        try {
            PreparedStatement preparedStatement = conn.prepareStatement(sql);
            preparedStatement.setInt(1, newRating);
            preparedStatement.setInt(2, Integer.parseInt(reviewId));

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
            closeConnection(conn);
        }

        return result;
    }

    @Override
    public boolean deleteUser(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            System.out.println("错误: 用户ID不能为空");
            return false;
        }

        Connection conn = getConnection();
        boolean result = false;

        try {
            // 开启事务
            conn.setAutoCommit(false);
            int authorId = Integer.parseInt(userId);
            // 1. 先检查用户是否存在
            if (!userExists(authorId,conn)) {
                System.out.println(" 用户不存在，ID: " + userId);
                return false;
            }

            // 2. 删除关注关系 (USER_FOLLOWING)
            int followingDeleted = deleteFollowingRelations(authorId,conn);

            // 3. 删除粉丝关系 (USER_FOLLOWERS)
            int followersDeleted = deleteFollowerRelations(authorId,conn);

            // 4. 删除用户主表 (USERS)
            int userDeleted = deleteUserMain(authorId,conn);

            // 提交事务
            conn.commit();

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
                conn.rollback();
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
                conn.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
            closeConnection(conn);
        }

        return result;
    }

    // 检查用户是否存在
    private boolean userExists(int authorId,Connection conn) throws SQLException {
        String sql = "SELECT AuthorId FROM USERS WHERE AuthorId = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, authorId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // 删除用户的关注关系 (该用户关注的人)
    private int deleteFollowingRelations(int authorId,Connection conn) throws SQLException {
        String sql = "DELETE FROM USER_FOLLOWING WHERE AuthorId = ? ";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, authorId);
            return pstmt.executeUpdate();
        }
    }

    // 删除用户的粉丝关系 (关注该用户的人)
    private int deleteFollowerRelations(int authorId,Connection conn) throws SQLException {
        String sql = "DELETE FROM USER_FOLLOWERS WHERE AuthorId = ? ";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, authorId);
            return pstmt.executeUpdate();
        }
    }

    // 删除用户主表记录
    private int deleteUserMain(int authorId,Connection conn) throws SQLException {
        String sql = "DELETE FROM USERS WHERE AuthorId = ? ";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, authorId);
            return pstmt.executeUpdate();
        }
    }
}
