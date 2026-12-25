package ru.reservio.config;

import org.hibernate.dialect.PostgreSQLDialect;
import org.hibernate.dialect.identity.IdentityColumnSupport;
import org.hibernate.dialect.identity.PostgreSQLIdentityColumnSupport;
import org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo;

/** В учебной схеме только PostgreSQL назначает идентификаторы, в том числе при прямой вставке. */
public class CoursePostgreSQLDialect extends PostgreSQLDialect {
    private static final IdentityColumnSupport IDENTITY = new PostgreSQLIdentityColumnSupport() {
        @Override
        public String getIdentityColumnString(int type) {
            return "generated always as identity";
        }
    };

    public CoursePostgreSQLDialect(DialectResolutionInfo info) {
        super(info);
    }

    @Override
    public IdentityColumnSupport getIdentityColumnSupport() {
        return IDENTITY;
    }
}
