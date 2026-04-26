package org.example.zkf.agent.domain;

import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 20位雪花ID生成器
 * 结构: 42位时间戳 + 10位工作机器ID + 12位序列号 = 64位 (但输出为小于20位的数字)
 */
@Component
public class SnowflakeIdGenerator {

    // ========================常量定义========================
    /**
     * 开始时间截 (2026-01-01 00:00:00)
     */
    private final long twepoch = 1767225600000L;

    /**
     * 机器ID所占的位数
     */
    private final long workerIdBits = 10L;

    /**
     * 序列号所占的位数
     */
    private final long sequenceBits = 12L;

    /**
     * 支持的最大机器ID，结果是1023 (这个移位算法可以很快的计算出几位二进制数所能表示的最大十进制数)
     */
    private final long maxWorkerId = ~(-1L << workerIdBits);

    /**
     * 序列号的最大值
     */
    private final long maxSequence = ~(-1L << sequenceBits);

    /**
     * 机器ID向左移12位
     */
    private final long workerIdShift = sequenceBits;

    /**
     * 时间截向左移22位(10+12)
     */
    private final long timestampLeftShift = sequenceBits + workerIdBits;

    /**
     * 生成序列的掩码，这里为4095 (0b111111111111=0xfff=4095)
     */
    private final long sequenceMask = ~(-1L << sequenceBits);

    // ========================实例变量========================
    /**
     * 工作机器ID(0~1023)
     */
    private long workerId;

    /**
     * 毫秒内序列(0~4095)
     */
    private AtomicLong sequence = new AtomicLong(0L);

    /**
     * 上次生成ID的时间截
     */
    private volatile long lastTimestamp = -1L;

    /**
     * 无参构造函数 - 自动生成workerId
     */
    public SnowflakeIdGenerator() {
        this.workerId = generateWorkerId();
    }

    /**
     * 构造函数
     *
     * @param workerId 工作ID (0~1023)
     */
    public SnowflakeIdGenerator(long workerId) {
        if (workerId > maxWorkerId || workerId < 0) {
            throw new IllegalArgumentException(
                    String.format("worker Id can't be greater than %d or less than 0", maxWorkerId));
        }
        this.workerId = workerId;
    }

    /**
     * 自动生成workerId（基于IP和PID）
     */
    private long generateWorkerId() {
        try {
            // 获取本机IP的最后一段
            String hostAddress = InetAddress.getLocalHost().getHostAddress();
            String[] ipParts = hostAddress.split("\\.");
            int ipPart = Integer.parseInt(ipParts[ipParts.length - 1]);
            
            // 获取进程ID
            String pid = ManagementFactory.getRuntimeMXBean().getName().split("@")[0];
            
            // 组合生成workerId (确保在0-1023范围内)
            return (ipPart + Integer.parseInt(pid)) % (maxWorkerId + 1);
        } catch (Exception e) {
            // 如果获取失败，使用随机数
            return (long)(Math.random() * (maxWorkerId + 1));
        }
    }

    /**
     * 获得下一个ID (该方法是线程安全的)
     *
     * @return SnowflakeId
     */
    public synchronized long nextId() {
        long timestamp = timeGen();

        // 如果当前时间小于上一次ID生成的时间戳，说明系统时钟回退过这个时候应当抛出异常
        if (timestamp < lastTimestamp) {
            throw new RuntimeException(
                    String.format("Clock moved backwards.  Refusing to generate id for %d milliseconds",
                            lastTimestamp - timestamp));
        }

        // 如果是同一时间生成的，则进行毫秒内序列
        if (lastTimestamp == timestamp) {
            // 序列号自增
            long currentSequence = sequence.incrementAndGet() & sequenceMask;
            if (currentSequence == 0) {
                // 毫秒内序列溢出，阻塞到下一毫秒,获得新的时间戳
                timestamp = tilNextMillis(lastTimestamp);
            } else {
                sequence.set(currentSequence);
            }
        } else {
            // 时间戳改变，毫秒内序列重置
            sequence.set(0L);
        }

        // 上次生成ID的时间截
        lastTimestamp = timestamp;

        // 移位并通过或运算拼到一起组成64位的ID
        return ((timestamp - twepoch) << timestampLeftShift) //
                | (workerId << workerIdShift) //
                | sequence.get();
    }

    /**
     * 阻塞到下一个毫秒，直到获得新的时间戳
     *
     * @param lastTimestamp 上次生成ID的时间截
     * @return 当前时间戳
     */
    protected long tilNextMillis(long lastTimestamp) {
        long timestamp = timeGen();
        while (timestamp <= lastTimestamp) {
            timestamp = timeGen();
        }
        return timestamp;
    }

    /**
     * 返回以毫秒为单位的当前时间
     *
     * @return 当前时间(毫秒)
     */
    protected long timeGen() {
        return System.currentTimeMillis();
    }

    /**
     * 获取机器ID
     * @return 机器ID
     */
    public long getWorkerId() {
        return workerId;
    }

    /**
     * 测试方法
     */
    public static void main(String[] args) {
        System.out.println("=== 20位雪花ID生成器测试 ===");

        // 创建生成器实例 (机器ID为1)
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1L);

        System.out.println("\n生成10个ID:");
        for (int i = 0; i < 10; i++) {
            long id = generator.nextId();
            String idStr = String.valueOf(id);
            System.out.printf("ID %2d: %s (长度: %d位)\n", i + 1, idStr, idStr.length());
        }

        System.out.println("\n多线程并发测试:");
        testConcurrency();

        System.out.println("\n不同机器ID测试:");
        testMultipleWorkers();
    }

    /**
     * 并发测试
     */
    public static void testConcurrency() {
        final SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1L);
        final int threadCount = 10;
        final int idPerThread = 100;
        final java.util.Set<Long> idSet = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

        Thread[] threads = new Thread[threadCount];
        for (int i = 0; i < threadCount; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < idPerThread; j++) {
                    idSet.add(generator.nextId());
                }
            });
        }

        long startTime = System.currentTimeMillis();
        for (Thread t : threads) {
            t.start();
        }

        for (Thread t : threads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        long endTime = System.currentTimeMillis();

        System.out.printf("并发生成 %d 个ID, 实际去重后 %d 个\n", threadCount * idPerThread, idSet.size());
        System.out.printf("耗时: %d ms\n", endTime - startTime);
        System.out.printf("唯一性验证: %s\n", idSet.size() == threadCount * idPerThread);

        // 检查ID长度
        boolean lengthValid = idSet.stream().allMatch(id -> String.valueOf(id).length() <= 20);
        System.out.printf("长度验证 (≤20位): %s\n", lengthValid);

        // 显示几个示例ID
        System.out.println("示例ID: " + idSet.stream().limit(5).map(String::valueOf).collect(java.util.stream.Collectors.toList()));
    }

    /**
     * 多机器ID测试
     */
    public static void testMultipleWorkers() {
        for (long workerId = 0; workerId < 5; workerId++) {
            SnowflakeIdGenerator gen = new SnowflakeIdGenerator(workerId);
            long id = gen.nextId();
            String idStr = String.valueOf(id);
            System.out.printf("机器ID %d -> ID: %s (长度: %d位)\n", workerId, idStr, idStr.length());
        }
    }
}