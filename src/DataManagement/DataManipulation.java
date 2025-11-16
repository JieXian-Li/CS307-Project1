package DataManagement;
import java.util.Map;


public interface DataManipulation {

    // 插入操作
    int insertUser(String str);

    // 查询操作
    boolean findUserById(String authorId);

    // 原有的单个更新方法
    boolean updateReviewRating(String reviewId, int newRating);

    // 删除操作
    boolean deleteUser(String userId);



//    // 批量操作（性能测试用）
//    long batchInsertUsers(int count);
//    long batchInsertRecipes(int count);
//    long batchQueryPerformance();
//    long batchUpdatePerformance();
//    long batchDeletePerformance();



}