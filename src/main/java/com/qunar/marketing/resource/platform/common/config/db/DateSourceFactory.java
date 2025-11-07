package com.qunar.marketing.resource.platform.common.config.db;

import com.qunar.db.resource.DataSourceFactory;
import com.qunar.db.resource.MasterDelegatorDataSource;
import com.qunar.db.resource.RWDelegatorDataSource;
import com.qunar.db.resource.impl.DefaultDataSourceFactory;
import com.qunar.marketing.resource.platform.common.enums.DataSourceTypeEnum;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.commons.lang.StringUtils;

import javax.sql.DataSource;

/**
 * @author xiaokai.lin
 * @date 2023/9/8 11:02
 */
public class DateSourceFactory {

    public static DataSource getDataSource(HikariDataSourceConfig config) {
        return getDataSource(null, config);
    }

    public static DataSource getDataSource(DataSourceFactory dataSourceFactory, HikariDataSourceConfig config) {
        if (dataSourceFactory == null) {
            dataSourceFactory = new DefaultDataSourceFactory();
        }
        DataSource dataSource;
        if (StringUtils.equalsIgnoreCase(DataSourceTypeEnum.PXC.name(), config.getType())) {
            dataSource = new RWDelegatorDataSource(config.getNamespace(),
                    config.getToken(),
                    config.getDbname(),
                    config.getCorePoolSize(),
                    config.getMaxPoolSize(),
                    config.getJdbcUrlOption(),
                    dataSourceFactory);
        } else if (StringUtils.equalsIgnoreCase(DataSourceTypeEnum.QMHA.name(), config.getType())) {
            dataSource = new MasterDelegatorDataSource(config.getNamespace(),
                    config.getToken(),
                    config.getDbname(),
                    config.getCorePoolSize(),
                    config.getMaxPoolSize(),
                    config.getJdbcUrlOption(),
                    dataSourceFactory);
        } else if (StringUtils.equalsIgnoreCase(DataSourceTypeEnum.MMM.name(), config.getType())) {
            dataSource = new HikariDataSource(config.getHikariConf());
        } else {
            throw new IllegalArgumentException("type:" + config.getType() + "is error");
        }
        return dataSource;
    }
}
