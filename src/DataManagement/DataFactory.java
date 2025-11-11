package DataManagement;

import java.lang.reflect.InvocationTargetException;

public class DataFactory {
    public static DataManipulation createDataManipulation(String type) {
        try {
            if ("database".equalsIgnoreCase(type)) {
                // 使用完整包名
                return (DataManipulation) Class.forName("DataManagement.DatabaseManipulation").newInstance();
            } else if ("file".equalsIgnoreCase(type)) {
                // 使用完整包名
                return (DataManipulation) Class.forName("DataManagement.FileManipulation").newInstance();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}
