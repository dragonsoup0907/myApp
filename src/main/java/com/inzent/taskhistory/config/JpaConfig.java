package com.inzent.taskhistory.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.Properties;

@Configuration
@EnableTransactionManagement // @Transactional 동작 
@EnableJpaRepositories(basePackages = "com.inzent.taskhistory.repository") // 적용 대상
@PropertySource("classpath:jdbc-${spring.profiles.active}.properties") // DB 접속 정보는 소스에 넣지 않고 환경별 파일로 (git에 올리지 않음)
public class JpaConfig {
    
    // DB 연결. HikariCP는 연결을 미리 만들어 두고 다시 쓴다 (요청마다 새로 연결하면 느림)
    @Bean
    public DataSource dataSource(Environment env) {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(env.getRequiredProperty("db.url"));
        config.setUsername(env.getRequiredProperty("db.username"));
        config.setPassword(env.getRequiredProperty("db.password"));
        return new HikariDataSource(config);
    }
    
    // 엔티티와 테이블 연결
    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
        LocalContainerEntityManagerFactoryBean emf = new LocalContainerEntityManagerFactoryBean();
        emf.setDataSource(dataSource);
        emf.setPackagesToScan("com.inzent.taskhistory.domain");
        emf.setJpaVendorAdapter(new HibernateJpaVendorAdapter());

        Properties props = new Properties();
        props.put("hibernate.hbm2ddl.auto", "validate"); // 엔티티와 테이블이 다르면 시작할 때 실패
        // 필드 이름 loginFailCount → 칼럼 이름 login_fail_count 로 자동 변환 (Spring Boot 기본값과 같음)
        props.put("hibernate.physical_naming_strategy",
                "org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy");
        emf.setJpaProperties(props);
        return emf;
    }
    
    // 트랜잭션 처리 관리자
    @Bean
    public PlatformTransactionManager transactionManager(EntityManagerFactory emf) {
        return new JpaTransactionManager(emf);
    }
}