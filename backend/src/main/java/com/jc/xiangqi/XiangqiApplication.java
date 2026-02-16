package com.jc.xiangqi;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.jc.xiangqi.mapper")
public class XiangqiApplication {

    public static void main(String[] args) {
        SpringApplication.run(XiangqiApplication.class, args);
    }
}
