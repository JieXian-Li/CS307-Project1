package DataManagement;
import DataManagement.DataFactory;
import DataManagement.DataManipulation;

import java.util.HashMap;
import java.util.Map;

public class Client {
    public static void main(String[] args) {
        if (args.length == 0) {

            return;
        }

        try {
            DataManipulation dm = new DataFactory().createDataManipulation(args[0]);

            // 解析命令行参数
            String operation = args.length > 1 ? args[1] : "all";
            int dataSize = args.length > 2 ? Integer.parseInt(args[2]) : 100;

            System.out.println("🚀 开始测试 - 数据源: " + args[0] + ", 操作: " + operation + ", 数据量: " + dataSize);

            // 根据操作类型执行测试
            switch (operation.toLowerCase()) {
                case "insert":
                    testInsertOperations(dm, dataSize);
                    break;
                case "query":
                    testQueryOperations(dm, dataSize);
                    break;
                case "update":
                    testUpdatePerformance(dm, dataSize);
                    break;
                case "delete":
                    testDeleteOperations(dm, dataSize);
                    break;
            }

        } catch (IllegalArgumentException e) {
            System.err.println("参数错误: " + e.getMessage());
        }


    }
    private static String generateUserData(int id) {
        String[] names = {"mickey", "minnie", "donald", "daisy", "goofy", "pikachu", "sonic", "mario"};
        String[] lastNames = {"mouse", "duck", "dog", "cat", "rabbit", "pokemon", "hedgehog", "hero"};
        String name = names[id % names.length] + lastNames[(id * 3) % lastNames.length];
        String gender = (id % 3 == 0) ? "Female" : "Male";
        int age = 10 + (id % 50);

        return String.format("%d,%s,%s,%d,%d,%d,,",
                300000 + id, name, gender, age, 0, 0);
    }

    private static long testInsertOperations(DataManipulation dm, int dataSize) {
        System.out.println("\n--- 插入操作测试 ---");
        long startTime = System.currentTimeMillis();
        int successCount = 0;
        for (int i = 0; i < dataSize; i++) {
            String userData = generateUserData(i);
            int result = dm.insertUser(userData);
            if (result == 1) {
                successCount++;
            }
            // 显示进度
            if ((i + 1) % 100 == 0) {
                System.out.println("已插入 " + (i + 1) + " 条用户记录");
            }
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        System.out.printf("插入完成: %d/%d 成功, 耗时: %d ms, 平均: %.2f ms/条%n",
                successCount, dataSize, duration, (double) duration / dataSize);

        return duration;
    }

    private static void testDeleteOperations(DataManipulation dm, int dataSize) {
        long startTime = System.currentTimeMillis();
        int deleteCount = Math.min(500, dataSize); // 最多删除500次
        int successCount = 0;
        int failureCount = 0;
        System.out.println("开始删除测试...");
        for (int i = 0; i < deleteCount; i++) {
            // 目前模拟300000id后面的
            String userId = String.valueOf(300300 + i);
            boolean result = dm.deleteUser(userId);
            if (result) {
                successCount++;
            } else {
                failureCount++;
            }
            // 显示进度
            if ((i + 1) % 100 == 0) {
                System.out.println("已执行 " + (i + 1) + " 次删除操作");
            }
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        System.out.printf("删除完成: %d/%d 成功, %d 失败, 总耗时: %d ms%n",
                successCount, deleteCount, failureCount, duration);
        System.out.printf("平均每次删除耗时: %.2f ms%n", (double) duration / deleteCount);
    }

    private static void testQueryOperations(DataManipulation fm, int queryCount) {
        System.out.println("\n=== 查询性能测试 ===");
        System.out.println("测试配置: " + queryCount + " 次查询");

        // 开始测试
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < queryCount; i++) {
            String testId = String.valueOf((int)(Math.random() * 30000) + 1);
            fm.findUserById(testId);
        }

        long endTime = System.currentTimeMillis();
        long totalTime = endTime - startTime;

        // 输出结果
        System.out.println("✅ 测试完成!");
        System.out.println("总耗时: " + totalTime + "ms");
        System.out.println("平均耗时: " + String.format("%.3f", totalTime / (double)queryCount) + "ms/次");
        System.out.println("性能: " + String.format("%.1f", queryCount / (totalTime / 1000.0)) + " QPS");
    }

    private static void testUpdatePerformance(DataManipulation dm, int updateCount) {
        System.out.println("\n=== 批量更新性能测试 ===");
        System.out.println("测试配置: " + updateCount + " 次更新");

        long startTime = System.currentTimeMillis();

        // 直接调用批量性能测试方法
        boolean result = dm.performanceTestBatchUpdate(updateCount);

        long endTime = System.currentTimeMillis();
        long totalTime = endTime - startTime;

        System.out.println("✅ 批量更新测试完成!");
        System.out.println("总耗时: " + totalTime + "ms");
        System.out.println("批量操作: " + updateCount + " 次更新");
        System.out.println("平均耗时: " + String.format("%.3f", totalTime / (double)updateCount) + "ms/次");
        System.out.println("性能: " + String.format("%.1f", updateCount / (totalTime / 1000.0)) + " OPS");
        System.out.println("结果: " + (result ? "成功" : "失败"));
    }




}
