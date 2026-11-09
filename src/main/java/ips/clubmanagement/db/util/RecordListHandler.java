package ips.clubmanagement.db.util;

import org.apache.commons.dbutils.ResultSetHandler;
import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RecordListHandler<T> implements ResultSetHandler<List<T>> {

    private final Class<T> recordClass;

    public RecordListHandler(Class<T> recordClass) {
        if (!recordClass.isRecord()) {
            throw new IllegalArgumentException(recordClass.getName() + " not a Java record");
        }
        this.recordClass = recordClass;
    }

    @Override
    public List<T> handle(ResultSet rs) throws SQLException {
        List<T> result = new ArrayList<>();
        RecordComponent[] components = recordClass.getRecordComponents();
        Class<?>[] paramTypes = new Class<?>[components.length];

        for (int i = 0; i < components.length; i++) {
            paramTypes[i] = components[i].getType();
        }

        try {
            Constructor<T> constructor = recordClass.getDeclaredConstructor(paramTypes);

            while (rs.next()) {
                Object[] args = new Object[components.length];
                for (int i = 0; i < components.length; i++) {
                    String name = components[i].getName();
                    Class<?> type = components[i].getType();
                    if (type == boolean.class || type == Boolean.class) {
                        args[i] = rs.getBoolean(name);
                    } else {
                        args[i] = rs.getObject(name, type);
                    }
                }
                result.add(constructor.newInstance(args));
            }
        } catch (ReflectiveOperationException e) {
            throw new SQLException("Error when instancing record: " + recordClass.getName(), e);
        }
        return result;
    }
}