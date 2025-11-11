package DataManagement;
import java.util.Map;


public interface DataManipulation {

    // 插入操作
    int insertUser(String str);

    // 查询操作
    String findUserById(String authorId);

    // 原有的单个更新方法
    boolean updateReviewRating(String reviewId, int newRating);

    // 添加批量更新方法声明
    boolean batchUpdateReviews(Map<String, Integer> updates);

    // 添加性能测试方法声明
    boolean performanceTestBatchUpdate(int updateCount);

    // 删除操作

    boolean deleteUser(String userId);

//    // 批量操作（性能测试用）
//    long batchInsertUsers(int count);
//    long batchInsertRecipes(int count);
//    long batchQueryPerformance();
//    long batchUpdatePerformance();
//    long batchDeletePerformance();



}