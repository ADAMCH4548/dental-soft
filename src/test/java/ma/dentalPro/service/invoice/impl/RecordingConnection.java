package ma.dentalPro.service.invoice.impl;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * A java.sql.Connection that does nothing except remember transaction calls.
 * Lets the real JdbcTransactionManager run in tests without a database.
 */
public class RecordingConnection {

    public final List<String> events = new ArrayList<>();

    private boolean autoCommit = true;

    public Connection connection() {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getAutoCommit":
                            return autoCommit;
                        case "setAutoCommit":
                            autoCommit = (Boolean) args[0];
                            events.add("setAutoCommit(" + autoCommit + ")");
                            return null;
                        case "commit":
                            events.add("commit");
                            return null;
                        case "rollback":
                            events.add("rollback");
                            return null;
                        default:
                            throw new UnsupportedOperationException(method.getName());
                    }
                });
    }

    public boolean committed() {
        return events.contains("commit");
    }

    public boolean rolledBack() {
        return events.contains("rollback");
    }
}
