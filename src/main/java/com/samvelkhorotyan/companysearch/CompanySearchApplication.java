package com.samvelkhorotyan.companysearch;

import com.samvelkhorotyan.companysearch.config.ScraperProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ScraperProperties.class)
public class CompanySearchApplication {

    public static void main(String[] args) {
        SpringApplication.run(CompanySearchApplication.class, args);
    }
}
