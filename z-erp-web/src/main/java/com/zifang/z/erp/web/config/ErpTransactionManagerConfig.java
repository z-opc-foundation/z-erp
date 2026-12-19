package com.zifang.z.erp.web.config;

import com.zifang.z.boot.datasource.starter.ModuleDataSourceTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * z-erp 事务管理器：因为 admin 排除了 DataSourceTransactionManagerAutoConfiguration，
 * 需要手工绑定到 {@code dataSourceErp}，供采购收货 / 销售发货的 {@code @Transactional} 使用。
 * 构建交给 z-boot-datasource-starter 的 {@link ModuleDataSourceTemplate#buildTransactionManager(DataSource)}。
 */
@Configuration
public class ErpTransactionManagerConfig extends ModuleDataSourceTemplate {

    @Bean("transactionManagerErp")
    public PlatformTransactionManager transactionManagerErp(@Qualifier("dataSourceErp") DataSource dataSourceErp) {
        return buildTransactionManager(dataSourceErp);
    }
}
