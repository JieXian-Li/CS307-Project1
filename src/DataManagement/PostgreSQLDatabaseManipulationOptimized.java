package DataManagement;

import java.sql.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class PostgreSQLDatabaseManipulationOptimized implements DataManipulation {
    private final BlockingQueue<Connection> connectionPool;
    private final String url;
    private final String user;
    private final String password;
    private final int poolSize;

    // 优化的连接参数////
    public PostgreSQLDatabaseManipulationOptimized() {
        this.url = "jdbc:postgresql://localhost:5432/postgres" +
                "?connectTimeout=5000" +
                "&socketTimeout=30000" +
                "&tcpKeepAlive=true" +
                "&loginTimeout=5";
        this.user = "test";
        this.password = "123456";
        this.poolSize = 5;  // 先使用较小的连接池

        this.connectionPool = new ArrayBlockingQueue<>(poolSize);
        initializeConnectionPool();
    }

    private void initializeConnectionPool() {
        try {
            int successfulConnections = 0;
            for (int i = 0; i < poolSize; i++) {
                try {
                    Connection conn = createNewConnection();
                    if (conn != null && connectionPool.offer(conn)) {
                        successfulConnections++;
                    }
                } catch (SQLException e) {
                    System.err.println("创建连接 " + i + " 失败: " + e.getMessage());
                }
            }
            System.out.println("✅ PostgreSQL 连接池初始化完成: " + successfulConnections + "/" + poolSize + " 连接就绪");
        } catch (Exception e) {
            System.err.println("❌ 连接池初始化异常: " + e.getMessage());
        }
    }

    private Connection createNewConnection() throws SQLException {
        long startTime = System.currentTimeMillis();
        Connection conn = DriverManager.getConnection(url, user, password);
        long endTime = System.currentTimeMillis();

        // 如果单次连接建立就超过100ms，说明有基础性能问题
        if (endTime - startTime > 100) {
            System.out.println("⚠️ 连接建立较慢: " + (endTime - startTime) + "ms");
        }

        return conn;
    }

    private Connection getConnection() throws SQLException {
        Connection conn = null;

        try {
            // 尝试从池中获取连接，超时时间100ms
            conn = connectionPool.poll(100, TimeUnit.MILLISECONDS);

            if (conn == null) {
                // 池中无可用连接，创建新连接
                conn = createNewConnection();
            } else {
                // 快速检查连接是否有效
                if (conn.isClosed()) {
                    conn = createNewConnection();
                }
            }

            return conn;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            // 被中断时直接创建新连接
            return createNewConnection();
        } catch (Exception e) {
            // 任何异常都创建新连接
            return createNewConnection();
        }
    }

    private void returnConnection(Connection conn) {
        if (conn == null) return;

        try {
            // 重置连接状态
            if (!conn.getAutoCommit()) {
                conn.setAutoCommit(true);
            }

            // 尝试归还到连接池
            if (!conn.isClosed()) {
                boolean offered = connectionPool.offer(conn);
                if (!offered) {
                    // 池已满，关闭连接
                    conn.close();
                }
            }
        } catch (SQLException e) {
            // 连接异常，静默关闭
            try {
                conn.close();
            } catch (SQLException ex) {
                // 忽略关闭异常
            }
        }
    }

    @Override
    public boolean findUserById(String userId) {
        long startTime = System.currentTimeMillis();
        Connection conn = null;

        try {
            conn = getConnection();
            String sql = "SELECT 1 FROM USERS WHERE AuthorId = ?";

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, Integer.parseInt(userId));

                try (ResultSet rs = pstmt.executeQuery()) {
                    boolean result = rs.next();
                    long endTime = System.currentTimeMillis();

                    if (endTime - startTime > 50) {
                        System.out.println("⚠️ 查询较慢: " + (endTime - startTime) + "ms");
                    }

                    return result;
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ 查询用户失败: " + e.getMessage());
            return false;
        } catch (NumberFormatException e) {
            System.err.println("❌ 用户ID格式错误: " + userId);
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

            // 解析用户数据
            String[] userInfo = str.split(",");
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
                System.out.println("✅ PostgreSQL 用户数据插入成功！用户ID: " + authorId);
                return 1;

            } catch (SQLException e) {
                conn.rollback();
                System.err.println("❌ PostgreSQL 插入用户失败: " + e.getMessage());
                return 0;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.err.println("❌ PostgreSQL 数据库连接异常: " + e.getMessage());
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
        long startTime = System.currentTimeMillis();
        Connection conn = null;

        try {
            conn = getConnection();
            String sql = "UPDATE REVIEWS SET Rating = ? WHERE ReviewId = ?";

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, newRating);
                pstmt.setInt(2, Integer.parseInt(reviewId));

                int rowsAffected = pstmt.executeUpdate();
                boolean result = rowsAffected > 0;

                long endTime = System.currentTimeMillis();
                long duration = endTime - startTime;

                if (duration > 100) {
                    System.out.println("⚠️ 更新操作较慢: " + duration + "ms");
                }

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

            // 静默删除 - 不检查用户是否存在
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
                System.out.println("✅ PostgreSQL 用户删除成功！ID: " + userId);
            } else {
                System.out.println("⚠️ PostgreSQL 用户不存在，ID: " + userId);
            }

            return userDeleted > 0;

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) {}
            }
            System.err.println("❌ PostgreSQL 删除用户失败: " + e.getMessage());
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

    // 连接池状态监控方法
    public void printPoolStatus() {
        System.out.println("📊 PostgreSQL 连接池状态: " + connectionPool.size() + "/" + poolSize + " 连接可用");
    }
}