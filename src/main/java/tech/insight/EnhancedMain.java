package tech.insight;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 演示增强调度服务的功能
 * @author: pengminwan
 * @CreateTime: 2026-03-01  11:50
 */
public class EnhancedMain {
    public static void main(String[] args) throws InterruptedException {
        EnhancedScheduleService scheduleService = new EnhancedScheduleService();

        System.out.println("=== 演示普通延迟任务 ===");
        String jobId1 = scheduleService.schedule(() -> {
            System.out.println(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " 这是100毫秒一次的任务");
        }, 100);

        Thread.sleep(1000);

        System.out.println("=== 演示Cron表达式任务 ===");
        // 每5秒执行一次 (秒 分 时 日 月 周)
        String cronJobId = scheduleService.scheduleCron(() -> {
            System.out.println(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " 这是Cron表达式任务，每5秒执行一次");
        }, "0/5 * * * * *");

        Thread.sleep(2000);

        System.out.println("=== 演示任务取消功能 ===");
        System.out.println("取消任务: " + jobId1);
        boolean cancelled = scheduleService.cancelJob(jobId1);
        System.out.println("取消结果: " + cancelled);

        System.out.println("当前活跃任务: " + scheduleService.getActiveJobIds());

        Thread.sleep(15000); // 让Cron任务运行一段时间

        System.out.println("=== 关闭调度服务 ===");
        scheduleService.shutdown();
    }
}
