package org.example.zkf.agent.zhengwuyun;

import org.example.zkf.agent.domain.SnowflakeIdGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ZhengwuyunApplicationTests {

    @Autowired
    private OllamaChatModel ollamaChatModel;

    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;

    @Test
    public void testChat() {

        String text = ollamaChatModel.call("你是谁");
        System.out.println(text);
    }


    @Test
    public void test1() {

        long id = snowflakeIdGenerator.nextId();
        System.out.println(id);
    }

}
