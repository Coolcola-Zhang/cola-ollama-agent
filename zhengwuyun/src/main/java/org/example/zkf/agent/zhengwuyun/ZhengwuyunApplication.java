package org.example.zkf.agent.zhengwuyun;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {
        "org.example.zkf.agent.zhengwuyun",
        "org.example.zkf.agent.aiengine",
        "org.example.zkf.agent.domain"
})
public class ZhengwuyunApplication {

    public static void main(String[] args) {
        SpringApplication.run(ZhengwuyunApplication.class, args);
    }

}
