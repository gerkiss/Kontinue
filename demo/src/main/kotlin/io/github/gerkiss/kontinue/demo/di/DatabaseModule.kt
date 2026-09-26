package io.github.gerkiss.kontinue.demo.di

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.jdbc.Database
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import javax.sql.DataSource

@Module
@Configuration
class DatabaseModule {

    @Single
    fun provideHikariConfig() = HikariConfig().apply {
        jdbcUrl = "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1"
        driverClassName = "org.h2.Driver"
        username = "root"
        password = ""
        maximumPoolSize = 3
        isAutoCommit = false
        transactionIsolation = "TRANSACTION_REPEATABLE_READ"
        validate()
    }

    @Single
    fun provideDatasource(config: HikariConfig): DataSource = HikariDataSource(config)

    @Single
    fun provideDatabase(dataSource: DataSource): Database = Database.connect(dataSource)
}
