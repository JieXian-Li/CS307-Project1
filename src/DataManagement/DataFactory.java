package DataManagement;

public class DataFactory {
    public static DataManipulation createDataManipulation(String type) {
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("数据源类型不能为空");
        }

        String normalizedType = type.toLowerCase().trim();
        System.out.println("DataFactory: 创建数据操作实例 - " + normalizedType);

        switch (normalizedType) {
            case "postgresql1.0":
                System.out.println("创建 PostgreSQL 数据库实例");
                return new PostgreSqlDatabaseManipulation();

            case "postgresql2.0":
                System.out.println("创建 PostgreSQL 2.0 实例 (优化版-连接池)");
                return new PostgreSQLDatabaseManipulationOptimized();

            case "file":
                System.out.println("创建文件操作实例");
                return new FileManipulation();

            case "mysql1.0":
                System.out.println("创建 MySQL 数据库实例");
                 return new MySqlDatabaseManipulation();

            case "mysql2.0":
                System.out.println("创建 MySQL 2.0 实例 (优化版-连接池)");
                return new MySqlDatabaseManipulationOptimized();

            default:
                System.err.println(" DataFactory: 未知的数据源类型 - " + type);
                throw new IllegalArgumentException("不支持的数据源类型: " + type);
        }
    }
}
