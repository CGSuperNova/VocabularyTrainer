package org.buzizi.com.vocabularyTrainer.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.file.FileConfiguration;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * HikariCP-backed database manager. SQLite by default, MySQL/MariaDB optional.
 */
public final class DatabaseManager {
    private final VocabularyTrainer plugin;
    private HikariDataSource dataSource;
    private String table;
    private String tablePrefix;
    private String type;

    public DatabaseManager(VocabularyTrainer plugin) {
        this.plugin = plugin;
    }

    public void init() throws SQLException {
        FileConfiguration cfg = plugin.getConfig();
        type = cfg.getString("database.type", "sqlite").toLowerCase();
        tablePrefix = cfg.getString("database.table-prefix", "vt_");
        table = tablePrefix + "player";
        int poolSize = cfg.getInt("database.pool-size", 8);

        HikariConfig hc = new HikariConfig();
        hc.setPoolName("VocabularyTrainerPool");
        hc.setMaximumPoolSize(type.equals("sqlite") ? Math.min(poolSize, 4) : poolSize);
        hc.setConnectionTimeout(10000);
        hc.setLeakDetectionThreshold(0);

        if (type.equals("mysql") || type.equals("mariadb")) {
            String host = cfg.getString("database.mysql.host", "localhost");
            int port = cfg.getInt("database.mysql.port", 3306);
            String db = cfg.getString("database.mysql.database", "vocabulary");
            String user = cfg.getString("database.mysql.username", "root");
            String pass = cfg.getString("database.mysql.password", "");
            boolean ssl = cfg.getBoolean("database.mysql.use-ssl", false);
            // MariaDB Connector/J speaks both MariaDB and MySQL wire protocols.
            // useSsl is the MariaDB driver's parameter name (case-insensitive).
            hc.setDriverClassName("org.mariadb.jdbc.Driver");
            hc.setJdbcUrl("jdbc:mariadb://" + host + ":" + port + "/" + db
                    + "?useSsl=" + ssl + "&autoReconnect=true");
            hc.setUsername(user);
            hc.setPassword(pass);
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        } else {
            // SQLite: keep the pool small; writes are serialised anyway.
            Path dbFile = plugin.getDataFolder().toPath()
                    .resolve(cfg.getString("database.sqlite-file", "vocabulary.db"));
            try {
                java.nio.file.Files.createDirectories(dbFile.getParent());
            } catch (Exception ignored) {}
            hc.setDriverClassName("org.sqlite.JDBC");
            hc.setJdbcUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
            hc.setMaximumPoolSize(1);
            hc.addDataSourceProperty("busy_timeout", "5000");
            hc.addDataSourceProperty("journal_mode", "WAL");
        }

        dataSource = new HikariDataSource(hc);
        createTables();
    }

    private void createTables() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + table + " ("
                + "uuid VARCHAR(36) PRIMARY KEY,"
                + "name VARCHAR(64) NOT NULL DEFAULT '',"
                + "book_id VARCHAR(128) NOT NULL DEFAULT '',"
                + "last_checkin_date VARCHAR(16) NOT NULL DEFAULT '',"
                + "streak INT NOT NULL DEFAULT 0,"
                + "total_checkins INT NOT NULL DEFAULT 0,"
                + "total_sessions INT NOT NULL DEFAULT 0,"
                + "correct_answers INT NOT NULL DEFAULT 0,"
                + "total_answers INT NOT NULL DEFAULT 0,"
                + "word_count INT NOT NULL DEFAULT 0"
                + ")";
        try (Connection c = getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
            // Migration for databases created before v1.1.4. The column may
            // already exist (new tables include it), so a failure is expected
            // and safe to ignore on both SQLite and MySQL/MariaDB.
            try {
                s.execute("ALTER TABLE " + table + " ADD COLUMN word_count INT NOT NULL DEFAULT 0");
            } catch (SQLException ignored) {
                // Column already present.
            }
        }
    }

    public Connection getConnection() throws SQLException {
        if (dataSource == null) throw new SQLException("Database is not initialised");
        return dataSource.getConnection();
    }

    public String table() { return table; }
    public String tablePrefix() { return tablePrefix; }
    public String type() { return type; }

    public void close() {
        if (dataSource != null && !dataSource.isClosed()) dataSource.close();
    }
}
