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
            throw new IllegalArgumentException(
                    recordClass.getName() + " not a Java record");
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
            Constructor<T> constructor =
                    recordClass.getDeclaredConstructor(paramTypes);

            while (rs.next()) {
                Object[] args = new Object[components.length];

                for (int i = 0; i < components.length; i++) {
                    String column = components[i].getName();
                    Class<?> type = components[i].getType();

                    args[i] = readColumn(rs, column, type);
                }

                result.add(constructor.newInstance(args));
            }

        } catch (ReflectiveOperationException e) {
            throw new SQLException(
                    "Error when instancing record: "
                            + recordClass.getName(), e);
        }

        return result;
    }

    private Object readColumn(
            ResultSet rs,
            String column,
            Class<?> type) throws SQLException {

        // JDBC necesita las clases envoltorio de los tipos primitivos
        Class<?> jdbcType = type;

        if (type == int.class) {
            jdbcType = Integer.class;
        } else if (type == long.class) {
            jdbcType = Long.class;
        } else if (type == boolean.class) {
            jdbcType = Boolean.class;
        } else if (type == double.class) {
            jdbcType = Double.class;
        } else if (type == float.class) {
            jdbcType = Float.class;
        } else if (type == short.class) {
            jdbcType = Short.class;
        } else if (type == byte.class) {
            jdbcType = Byte.class;
        }

        if (type == char.class || type == Character.class) {
            String value = rs.getString(column);

            if (value == null && type == Character.class) {
                return null;
            }

            if (value == null || value.length() != 1) {
                throw new SQLException(
                        "Invalid char value in column " + column);
            }

            return value.charAt(0);
        }

        Object value = rs.getObject(column, jdbcType);

        if (value == null && type.isPrimitive()) {
            throw new SQLException(
                    "NULL value for primitive field " + column);
        }

        return value;
    }
}
