package com.canteengo.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Configuration
@ConditionalOnProperty(name = "spring.datasource.read-replica.enabled", havingValue = "true")
public class ReadReplicaDataSourceConfig {

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.write")
    public HikariConfig writeHikariConfig() {
        return new HikariConfig();
    }

    @Bean
    @ConfigurationProperties("spring.datasource.read")
    public HikariConfig readHikariConfig() {
        return new HikariConfig();
    }

    @Bean
    public DataSource writeDataSource(HikariConfig writeHikariConfig) {
        return new HikariDataSource(writeHikariConfig);
    }

    @Bean
    public DataSource readDataSource(HikariConfig readHikariConfig) {
        return new HikariDataSource(readHikariConfig);
    }

    @Bean
    @Primary
    public DataSource routingDataSource(DataSource writeDataSource, DataSource readDataSource) {
        Map<Object, Object> targetDataSources = new HashMap<>();
        targetDataSources.put("WRITE", writeDataSource);
        targetDataSources.put("READ", readDataSource);

        RoutingDataSource routingDataSource = new RoutingDataSource();
        routingDataSource.setDefaultTargetDataSource(writeDataSource);
        routingDataSource.setTargetDataSources(targetDataSources);

        log.info("Read replica routing datasource configured");
        return routingDataSource;
    }

    public static class RoutingDataSource extends AbstractRoutingDataSource {
        private static final ThreadLocal<String> CONTEXT = new ThreadLocal<>();

        public static void useReadReplica() {
            CONTEXT.set("READ");
        }

        public static void useWriteReplica() {
            CONTEXT.set("WRITE");
        }

        public static void clear() {
            CONTEXT.remove();
        }

        @Override
        protected Object determineCurrentLookupKey() {
            String context = CONTEXT.get();
            return context != null ? context : "WRITE";
        }
    }
}
