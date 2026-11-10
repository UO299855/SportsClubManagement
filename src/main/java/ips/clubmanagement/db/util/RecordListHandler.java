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

        // char / Character: no todos los drivers soportan getObject(col, Character.class),
        // así que se lee como String y se toma el primer carácter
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

        // getObject requiere tipos envoltorio (Integer, Long, etc.) en lugar de primitivos
        // Boolean también pasa por aquí: se conserva el NULL en Boolean (getBoolean lo convertiría en false)
        Object value = rs.getObject(column, toObjectType(type));

        if (value == null && type.isPrimitive()) {
            throw new SQLException(
                    "NULL value for primitive field " + column);
        }

        return value;
    }

    private Class<?> toObjectType(Class<?> clazz) {
        if (!clazz.isPrimitive()) {
            return clazz;
        }
        if (clazz == int.class) return Integer.class;
        if (clazz == long.class) return Long.class;
        if (clazz == boolean.class) return Boolean.class;
        if (clazz == double.class) return Double.class;
        if (clazz == float.class) return Float.class;
        if (clazz == short.class) return Short.class;
        if (clazz == byte.class) return Byte.class;
        if (clazz == char.class) return Character.class;
        return clazz;
    }
}