package DataManagement;

import java.sql.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class MySqlDatabaseManipulationOptimized implements DataManipulation {
    private BlockingQueue<Connection> connectionPool;
    private String url = "jdbc:mysql://localhost:3306/lab?useSSL=false&serverTimezone=UTC&rewriteBatchedStatements=true";
    private String user = "root";
    private String password = "123456";
    private int poolSize = 10;

    public MySqlDatabaseManipulationOptimized() {
        initializeConnectionPool();
    }

    private void initializeConnectionPool() {
        connectionPool = new ArrayBlockingQueue<>(poolSize);

        try {
            // 初始化连接池
            for (int i = 0; i < poolSize; i++) {
                Connection conn = DriverManager.getConnection(url, user, password);
                connectionPool.offer(conn);
            }
            System.out.println("✅ 自定义连接池初始化成功，池大小: " + poolSize);
        } catch (SQLException e) {
            System.err.println("❌ 连接池初始化失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Connection getConnection() throws SQLException {
        try {
            // 使用 poll 而不是 take，添加超时时间
            Connection conn = connectionPool.poll(100, TimeUnit.MILLISECONDS);

            if (conn == null) {
                // 池中无可用连接，快速创建新连接
                System.out.println("⚡ 连接池无可用连接，创建新连接");
                conn = DriverManager.getConnection(url, user, password);
            }

            // 快速检查连接（减少验证开销）
            if (conn.isClosed()) {
                conn = DriverManager.getConnection(url, user, password);
            }

            return conn;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            // 被中断时直接创建新连接
            return DriverManager.getConnection(url, user, password);
        }
    }

    private void returnConnection(Connection conn) {
        if (conn != null) {
            // 将连接返回到池中
            connectionPool.offer(conn);
        }
    }

    @Override
    public boolean findUserById(String userId) {
        String sql = "SELECT 1 FROM USERS WHERE AuthorId = ?";
        Connection conn = null;

        try {
            conn = getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, Integer.parseInt(userId));
                try (ResultSet rs = pstmt.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            System.err.println("查询用户失败: " + e.getMessage());
            return false;
        } catch (NumberFormatException e) {
            System.err.println("用户ID格式错误: " + userId);
            return false;
        } finally {
            returnConnection(conn);
        }
    }

    @Override
    public int insertUser(String str) {
        Connection conn = null;
        try {
            conn = getConnection();

            // 复制你原来的解析逻辑
            String userInfo[] = str.split(",");
            int authorId = Integer.parseInt(userInfo[0]);
            String authorName = userInfo[1];
            String gender = userInfo[2];
            int age = Integer.parseInt(userInfo[3]);
            int followers = Integer.parseInt(userInfo[4]);
            int following = Integer.parseInt(userInfo[5]);

            String[] mainParts = str.split("\"\"\"");

            // 解析粉丝用户ID列表
            java.util.List<Integer> followerUserIds = new java.util.ArrayList<>();
            if (followers != 0 && mainParts.length > 1) {
                String[] follower = mainParts[1].split(",");
                for (String s : follower) {
                    if (!s.trim().isEmpty()) {
                        followerUserIds.add(Integer.parseInt(s.trim()));
                    }
                }
            }

            // 解析关注用户ID列表
            java.util.List<Integer> followingUserIds = new java.util.ArrayList<>();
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

            try {
                // 1. 插入用户主表
                try (PreparedStatement pstmt1 = conn.prepareStatement(sql1)) {
                    pstmt1.setInt(1, authorId);
                    pstmt1.setString(2, authorName);
                    pstmt1.setString(3, gender);
                    pstmt1.setInt(4, age);
                    pstmt1.setInt(5, followers);
                    pstmt1.setInt(6, following);
                    pstmt1.executeUpdate();
                }

                // 2. 插入关注关系
                if (following != 0 && !followingUserIds.isEmpty()) {
                    try (PreparedStatement pstmt2 = conn.prepareStatement(sql2)) {
                        for (Integer followingId : followingUserIds) {
                            pstmt2.setInt(1, authorId);
                            pstmt2.setInt(2, followingId);
                            pstmt2.addBatch();
                        }
                        pstmt2.executeBatch();
                    }
                }

                // 3. 插入粉丝关系
                if (followers != 0 && !followerUserIds.isEmpty()) {
                    try (PreparedStatement pstmt3 = conn.prepareStatement(sql3)) {
                        for (Integer followerId : followerUserIds) {
                            pstmt3.setInt(1, authorId);
                            pstmt3.setInt(2, followerId);
                            pstmt3.addBatch();
                        }
                        pstmt3.executeBatch();
                    }
                }

                conn.commit();
//                System.out.println("✅ 所有用户数据插入成功！用户ID: " + authorId);
                return 1;

            } catch (SQLException e) {
                conn.rollback();
                System.err.println("❌ 插入用户失败: " + e.getMessage());
                return 0;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.err.println("❌ 数据库连接异常: " + e.getMessage());
            return 0;
        } catch (Exception e) {
            System.err.println("❌ 解析用户数据失败: " + e.getMessage());
            return 0;
        } finally {
            returnConnection(conn);
        }
    }

    @Override
    public boolean updateReviewRating(String reviewId, int newRating) {
        Connection conn = null;
        try {
            conn = getConnection();
            String sql = "UPDATE REVIEWS SET Rating = ? WHERE ReviewId = ?";

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, newRating);
                pstmt.setInt(2, Integer.parseInt(reviewId));
                int rowsAffected = pstmt.executeUpdate();
                boolean result = rowsAffected > 0;

//                if (result) {
//                    System.out.println("✅ 评价评分更新成功！评价ID: " + reviewId + ", 新评分: " + newRating);
//                } else {
//                    System.out.println("⚠️ 未找到评价ID: " + reviewId);
//                }
                return result;
            }
        } catch (SQLException e) {
            System.err.println("❌ 更新评价评分失败: " + e.getMessage());
            return false;
        } catch (NumberFormatException e) {
            System.err.println("❌ 评价ID格式错误: " + reviewId);
            return false;
        } finally {
            returnConnection(conn);
        }
    }

    @Override
    public boolean deleteUser(String userId) {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);
            int authorId = Integer.parseInt(userId);

            // 检查用户是否存在
            String checkSql = "SELECT AuthorId FROM USERS WHERE AuthorId = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setInt(1, authorId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("⚠️ 用户不存在，ID: " + userId);
                        return false;
                    }
                }
            }

            // 删除关注关系
            String sql1 = "DELETE FROM USER_FOLLOWING WHERE AuthorId = ?";
            String sql2 = "DELETE FROM USER_FOLLOWERS WHERE AuthorId = ?";
            String sql3 = "DELETE FROM USERS WHERE AuthorId = ?";

            int followingDeleted, followersDeleted, userDeleted;

            try (PreparedStatement p1 = conn.prepareStatement(sql1)) {
                p1.setInt(1, authorId);
                followingDeleted = p1.executeUpdate();
            }

            try (PreparedStatement p2 = conn.prepareStatement(sql2)) {
                p2.setInt(1, authorId);
                followersDeleted = p2.executeUpdate();
            }

            try (PreparedStatement p3 = conn.prepareStatement(sql3)) {
                p3.setInt(1, authorId);
                userDeleted = p3.executeUpdate();
            }

            conn.commit();

            if (userDeleted > 0) {
//                System.out.println("✅ 用户删除成功！");
//                System.out.println("   用户ID: " + userId);
//                System.out.println("   删除关注关系: " + followingDeleted + " 条");
//                System.out.println("   删除粉丝关系: " + followersDeleted + " 条");
//                System.out.println("   删除用户记录: " + userDeleted + " 条");
                return true;
            }
            return false;

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) {}
            }
            System.err.println("❌ 删除用户失败: " + e.getMessage());
            return false;
        } catch (NumberFormatException e) {
            System.err.println("❌ 用户ID格式错误: " + userId);
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException e) {}
            }
            returnConnection(conn);
        }
    }
}