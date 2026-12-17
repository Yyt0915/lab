package com.rsp;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.rsp.mapper")
public class RspApplication {
    public static void main(String[] args) {
        SpringApplication.run(RspApplication.class, args);
    }
}
