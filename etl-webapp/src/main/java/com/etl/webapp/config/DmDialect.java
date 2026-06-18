package com.etl.webapp.config;

import org.hibernate.dialect.OracleDialect;

/**
 * 达梦数据库 Hibernate 方言（Hibernate 6.x）。
 * 达梦 DM8 兼容 Oracle 语法，扩展 OracleDialect。
 */
public class DmDialect extends OracleDialect {

    public DmDialect() {
        super();
    }

    public DmDialect(org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo info) {
        super(info);
    }
}
