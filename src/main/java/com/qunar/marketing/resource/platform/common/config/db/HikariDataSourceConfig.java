package com.qunar.marketing.resource.platform.common.config.db;

import com.zaxxer.hikari.HikariConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 3M数据库配置
 * @author xiaokai.lin
 * @date 2023/9/8 10:57
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HikariDataSourceConfig {

    private String url;

    private String namespace;

    private String type;

    private String username;

    private String password;

    private String dbname;

    private int corePoolSize;

    private int maxPoolSize;

    private String jdbcUrlOption;

    private String commit;

    private String token;

    public HikariConfig getHikariConf() {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName("com.mysql.jdbc.Driver");
        // 数据源
        config.setJdbcUrl(this.getUrl());
        // 用户名
        config.setUsername(this.getUsername());
        // 密码
        config.setPassword(this.getPassword());
        config.setMaximumPoolSize(20);
        // 是否自定义配置，为true时下面两个参数才生效
        config.addDataSourceProperty("cachePrepStmts", "true");
        // 连接池大小默认25，官方推荐250-500
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        //单条语句最大长度默认256，官方推荐2048
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        // 新版本MySQL支持服务器端准备，开启能够得到显著性能提升
        config.addDataSourceProperty("useServerPrepStmts", "true");
        config.addDataSourceProperty("useLocalSessionState", "true");
        config.addDataSourceProperty("rewriteBatchedStatements", "true");
        config.addDataSourceProperty("cacheResultSetMetadata", "true");
        config.addDataSourceProperty("cacheServerConfiguration", "true");
        config.addDataSourceProperty("elideSetAutoCommits", "true");
        config.addDataSourceProperty("maintainTimeStats", "false");
        return config;
    }
}
