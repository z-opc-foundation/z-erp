package com.zifang.z.erp.web.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * z-erp 事务管理器：因为 admin 排除了 DataSourceTransactionManagerAutoConfiguration，
 * 需要手工绑定到 {@code dataSourceErp}，供采购收货 / 销售发货的 {@code @Transactional} 使用。
 */
@Configuration
public class ErpTransactionManagerConfig {

    @Bean("transactionManagerErp")
    public PlatformTransactionManager transactionManagerErp(@Qualifier("dataSourceErp") DataSource dataSourceErp) {
        DataSourceTransactionManager tm = new DataSourceTransactionManager();
        tm.setDataSource(dataSourceErp);
        return tm;
    }
}
