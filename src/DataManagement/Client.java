package DataManagement;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class Client {
    // 创建原子计数器，初始值为0
    private static final AtomicInteger idCounter = new AtomicInteger(0);
    public static void main(String[] args) {

        if (args.length == 0) {
            System.out.println("错误: 缺少参数");
            return;
        }

        try {
            DataManipulation dm = new DataFactory().createDataManipulation(args[0]);
            System.out.println(" DataManipulation 实例创建成功");

            String operation = args[1];
            int dataSize = args.length > 2 ? Integer.parseInt(args[2]) : 100;
            int threadCount = args.length > 3 ? Integer.parseInt(args[3]) : 10;

            System.out.println(" 开始测试 - 数据源: " + args[0] + ", 操作: " + operation +
                    ", 数据量: " + dataSize + ", 线程数: " + threadCount);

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
                case "concurrent":  // 新增并发测试
                    testConcurrentOperations(dm, threadCount, dataSize);
                    break;
                default:
                    System.out.println("未知操作类型: " + operation);
            }

        } catch (IllegalArgumentException e) {
            System.err.println("参数错误: " + e.getMessage());
            System.out.println("正确用法: java Client [数据源] [操作类型] [数据量] [线程数]");
        } catch (Exception e) {
            System.err.println("测试执行错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static String generateUserData(int id) {
        String[] names = {"mickey", "minnie", "donald", "daisy", "goofy", "pikachu", "sonic", "mario"};
        String[] lastNames = {"mouse", "duck", "dog", "cat", "rabbit", "pokemon", "hedgehog", "hero"};
        String name = names[id % names.length] + lastNames[(id * 3) % lastNames.length];
        String gender = (id % 3 == 0) ? "Female" : "Male";
        int age = 10 + (id % 50);
        // 生成粉丝数和关注数（0-100之间）
        Random random = new Random(id); // 使用固定种子保证可重复性
        int followers = random.nextInt(101);
        int following = random.nextInt(101);

        String followerUsers = generateRelationshipIds(followers, random);
        String followingUsers = generateRelationshipIds(following, random);

        return String.format("%d,%s,%s,%d,%d,%d,%s,%s",
                300000 + id, name, gender, age, followers, following,
                followerUsers, followingUsers);
    }

    private static List<String> generateTestData(int dataSize) {
        List<String> testData = new ArrayList<>(dataSize);
        for (int i = 0; i < dataSize; i++) {
            String userData = generateUserData(i);
            testData.add(userData);
        }
        return testData;
    }

    private static String generateRelationshipIds(int count, Random random) {
        if (count <= 0) {
            return "";
        }
        Set<Integer> relationshipIds = new HashSet<>();
        // 生成不重复的ID，范围在200000内
        while (relationshipIds.size() < count) {
            // 生成200000范围内的ID
            int potentialId = random.nextInt(200000);
            relationshipIds.add(potentialId);
        }

        // 转换为逗号分隔的字符串
        return "\"\"\"" + relationshipIds.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(",")) + "\"\"\"";
    }

    private static void testInsertOperations(DataManipulation dm, int dataSize) {
        System.out.println("\n=== 插入操作测试 ===");
        System.out.println("测试配置: " + dataSize + " 次插入");
        int successCount = 0;
        List<String> testData = generateTestData(dataSize);
        long startTime = System.currentTimeMillis();
        for (String testDatum : testData) {
            try {
                int result = dm.insertUser(testDatum);
                if (result == 1) {
                    successCount++;
                }
            } catch (Exception e) {

            }
        }
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        System.out.printf("插入完成: %d/%d 成功, 耗时: %d ms, 平均: %.2f ms/条%n",
                successCount, dataSize, duration, (double) duration / dataSize);
    }

    private static void testDeleteOperations(DataManipulation dm, int dataSize) {
        int deleteCount = Math.min(500, dataSize);
        System.out.println("\n=== 删除性能测试 ===");
        System.out.println("测试配置: " + deleteCount + " 次删除");
        int successCount = 0;
        Random random = new Random();
        long startTime = System.currentTimeMillis();
        for (int i = 0; i < deleteCount; i++) {
            // 随机生成300000范围内的用户ID
            String userId = String.valueOf(300000 + random.nextInt(100));
            boolean result = dm.deleteUser(userId);
            if (result) {
                successCount++;
            }
        }
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        System.out.printf("删除完成: %d/%d 成功, 总耗时: %d ms%n",
                successCount, deleteCount, duration);
        System.out.printf("平均每次删除耗时: %.2f ms%n", (double) duration / deleteCount);
    }

    private static void testQueryOperations(DataManipulation fm, int queryCount) {
        System.out.println("\n=== 查询性能测试 ===");
        System.out.println("测试配置: " + queryCount + " 次查询");

        long startTime = System.currentTimeMillis();
        for (int i = 0; i < queryCount; i++) {
            String testId = String.valueOf((int)(Math.random() * 30000) + 1);
            fm.findUserById(testId);
        }

        long endTime = System.currentTimeMillis();
        long totalTime = endTime - startTime;

        // 输出结果
        System.out.println("总耗时: " + totalTime + "ms");
        System.out.println("平均耗时: " + String.format("%.3f", totalTime / (double)queryCount) + "ms/次");
        System.out.println("性能: " + String.format("%.1f", queryCount / (totalTime / 1000.0)) + " QPS");
    }

    private static void testUpdatePerformance(DataManipulation dm, int updateCount) {
        System.out.println("\n=== 批量更新性能测试 ===");
        System.out.println("测试配置: " + updateCount + " 次更新");
        int successCount = 0;
        List<TestUpdate> testUpdates = generateUpdateTestData(updateCount);
        // 预热操作
        System.gc();
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            // 忽略中断异常
        }
        long startTime = System.currentTimeMillis();
        for (TestUpdate update : testUpdates) {
            boolean success = dm.updateReviewRating(update.reviewId, update.rating);
            if (success) {
                successCount++;
            }
        }
        long endTime = System.currentTimeMillis();
        long totalTime = endTime - startTime;

        System.out.println("总耗时: " + totalTime + "ms");
        System.out.println("批量操作: " + updateCount + " 次更新");
        System.out.println("平均耗时: " + String.format("%.3f", totalTime / (double)updateCount) + "ms/次");
        System.out.println("性能: " + String.format("%.1f", updateCount / (totalTime / 1000.0)) + " OPS");
    }

    private static class TestUpdate {
        String reviewId;
        int rating;

        TestUpdate(String reviewId, int rating) {
            this.reviewId = reviewId;
            this.rating = rating;
        }
    }

    private static List<TestUpdate> generateUpdateTestData(int count) {
        List<TestUpdate> testData = new ArrayList<>();
        Random random = new Random();

        for (int i = 0; i < count; i++) {
            // 生成1-200000的随机reviewId
            String reviewId = String.valueOf(random.nextInt(200000) + 1);

            // 生成1-5的随机整数rating
            int rating = random.nextInt(5) + 1;

            testData.add(new TestUpdate(reviewId, rating));
        }

        return testData;
    }

    private static void testConcurrentOperations(DataManipulation dm, int threadCount, int operationsPerThread) {
        System.out.println("\n=== 高并发性能测试 ===");
        System.out.println("测试配置: " + threadCount + " 个线程, 每个线程 " + operationsPerThread + " 次操作");
        System.out.println("总操作数: " + (threadCount * operationsPerThread));

        // 创建线程池
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<ThreadResult>> futures = new ArrayList<>();

        long startTime = System.currentTimeMillis();

        // 提交任务
        for (int i = 0; i < threadCount; i++) {
            Future<ThreadResult> future = executor.submit(new ConcurrentTestTask(dm, operationsPerThread, i));
            futures.add(future);
        }

        // 等待所有任务完成
        executor.shutdown();
        try {
            executor.awaitTermination(10, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        long endTime = System.currentTimeMillis();
        long totalTime = endTime - startTime;

        // 收集结果
        int totalSuccessCount = 0;
        int totalFailureCount = 0;
        for (Future<ThreadResult> future : futures) {
            try {
                ThreadResult result = future.get();
                totalSuccessCount += result.successCount;
                totalFailureCount += result.failureCount;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // 输出结果
        System.out.println("并发测试完成:");
        System.out.println("总耗时: " + totalTime + "ms");
        System.out.println("成功操作: " + totalSuccessCount);
        System.out.println("失败操作: " + totalFailureCount);
        System.out.println("平均延迟: " + String.format("%.2f", totalTime / (double)(totalSuccessCount + totalFailureCount)) + "ms/操作");
    }

    // 线程任务结果类
    private static class ThreadResult {
        int successCount;
        int failureCount;

        ThreadResult(int successCount, int failureCount) {
            this.successCount = successCount;
            this.failureCount = failureCount;
        }
    }

    // 并发测试任务
    private static class ConcurrentTestTask implements Callable<ThreadResult> {
        private final DataManipulation dm;
        private final int operations;
        private final int threadId;
        private final Random random;

        public ConcurrentTestTask(DataManipulation dm, int operations, int threadId) {
            this.dm = dm;
            this.operations = operations;
            this.threadId = threadId;
            this.random = new Random(threadId);
        }

        @Override
        public ThreadResult call() {
            int successCount = 0;
            int failureCount = 0;

            for (int i = 0; i < operations; i++) {
                try {
                    // 随机选择操作类型 (查询:40%, 更新:30%, 插入:20%, 删除:10%)
                    int operationType = random.nextInt(100);
                    boolean success = false;

                    if (operationType < 40) {
                        // 查询操作
                        String userId = String.valueOf(random.nextInt(3000) + 1);
                        dm.findUserById(userId);
                        success = true;
                    } else if (operationType < 70) {
                        // 更新操作
                        String reviewId = String.valueOf(random.nextInt(20000) + 1);
                        int rating = random.nextInt(5) + 1;
                        success = dm.updateReviewRating(reviewId, rating);
                    } else if (operationType < 90) {
                        // 插入操作
                        int uniqueId = idCounter.getAndIncrement();
                        String userData = generateUserData(uniqueId);
                        int result = dm.insertUser(userData);
                        success = (result == 1);
                    } else {
                        // 删除操作 - 先插入一个临时用户，然后立即删除
                        int tempUserId = 600000 + threadId * 1000 + i;  // 确保唯一
                        String userData = generateUserData(tempUserId);

                        // 1. 先插入
                        int insertResult = dm.insertUser(userData);
                        if (insertResult == 1) {
                            // 2. 然后立即删除
                            success = dm.deleteUser(String.valueOf(tempUserId + 300000));
                            System.out.printf("🔄 线程%d 插入后删除: %s -> %s\n",
                                    threadId, tempUserId, success ? "成功" : "失败");
                        } else {
                            success = false;
                        }
                    }
                    if (success) {
                        successCount++;
                    } else {
                        failureCount++;
                    }

                } catch (Exception e) {
                    failureCount++;
                }
            }

            return new ThreadResult(successCount, failureCount);
        }
    }

}
