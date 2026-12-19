package com.zifang.z.erp.web.config;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.zifang.z.boot.datasource.starter.ModuleDataSourceTemplate;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;

/**
 * z-erp 独立数据源 + SqlSessionFactory（走 z.base.db.erp.*，缺省回落 z.base.db.default.*）。
 */
@Configuration
@MapperScan(basePackages = "com.zifang.z.erp.core.domain.mapper", sqlSessionFactoryRef = "sqlSessionFactoryErp")
public class ErpModuleDataSource extends ModuleDataSourceTemplate {

    @Bean("dataSourceErp")
    public DataSource dataSource(Environment env) {
        return buildDataSource(env, "erp");
    }

    @Bean("sqlSessionFactoryErp")
    public MybatisSqlSessionFactoryBean sqlSessionFactory(DataSource dataSourceErp) throws Exception {
        return buildSqlSessionFactory(dataSourceErp, "com.zifang.z.erp.core.domain.entity");
    }
}
