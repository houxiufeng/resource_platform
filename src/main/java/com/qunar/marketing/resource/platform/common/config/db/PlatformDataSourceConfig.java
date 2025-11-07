package com.qunar.marketing.resource.platform.common.config.db;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import tk.mybatis.mapper.autoconfigure.SpringBootVFS;
import tk.mybatis.spring.annotation.MapperScan;

import javax.sql.DataSource;

@Configuration
@EnableTransactionManagement
@ConditionalOnClass(DataSource.class)
@PropertySource("classpath:mysql.properties")
@MapperScan(basePackages = {
        "com.qunar.marketing.resource.platform.position.mapper"},
        sqlSessionFactoryRef = "platformSqlSessionFactory")
public class PlatformDataSourceConfig {

    @Bean("resPlatformDataSourceConfig")
    public HikariDataSourceConfig getHikariConf(@Value("${platform.mysql.type}") String type,
                                                @Value("${platform.mysql.namespace}") String namespace,
                                                @Value("${platform.mysql.username}") String username,
                                                @Value("${platform.mysql.password}") String password,
                                                @Value("${platform.mysql.dbname}") String dbname,
                                                @Value("${platform.mysql.maxPoolSize}") int maxPoolSize,
                                                @Value("${platform.mysql.corePoolSize}") int corePoolSize,
                                                @Value("${platform.mysql.jdbcUrlOption}") String params,
                                                @Value("${platform.mysql.commit}") String autocommit,
                                                @Value("${platform.mysql.token}") String token) {
        return HikariDataSourceConfig.builder()
                .type(type)
                .namespace(namespace)
                .username(username)
                .password(password)
                .dbname(dbname)
                .maxPoolSize(maxPoolSize)
                .corePoolSize(corePoolSize)
                .jdbcUrlOption(params)
                .commit(autocommit)
                .token(token)
                .build();
    }

    @Bean("platformDataSource")
    public DataSource DataSource(@Qualifier("resPlatformDataSourceConfig") HikariDataSourceConfig config) {
        return DateSourceFactory.getDataSource(config);
    }

    @Bean("platformSqlSessionFactory")
    public SqlSessionFactory sqlSessionFactory(@Qualifier("platformDataSource") DataSource dataSource) throws Exception {
        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setVfs(SpringBootVFS.class);
        // 配置mybatis运行时参数
        org.apache.ibatis.session.Configuration configuration = new org.apache.ibatis.session.Configuration();
        // 自动将数据库中的下划线转换为驼峰格式
        configuration.setMapUnderscoreToCamelCase(true);
        factory.setConfiguration(configuration);
        //添加XML目录
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        try {
            factory.setMapperLocations(resolver.getResources("classpath:mapper/*.xml"));
            return factory.getObject();
        } catch (Exception e) {
            return null;
        }
    }

    @Bean("transactionManager")
    public DataSourceTransactionManager annotationDrivenTransactionManager(@Qualifier("platformDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
