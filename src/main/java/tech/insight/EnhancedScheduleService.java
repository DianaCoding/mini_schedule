package tech.insight;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.locks.LockSupport;

/**
 * 增强的调度服务，支持可中断任务和Cron表达式
 * @author: pengminwan
 * @CreateTime: 2026-03-01  11:48
 */
public class EnhancedScheduleService {

    private final Trigger trigger = new Trigger();
    private final ExecutorService executorService = Executors.newFixedThreadPool(6);
    private final ConcurrentHashMap<String, CancellableJob> activeJobs = new ConcurrentHashMap<>();

    /**
     * 调度普通延迟任务
     */
    public String schedule(Runnable task, long delay) {
        CancellableJob job = new CancellableJob();
        job.setTask(() -> {
            if (!job.isCancelled()) {
                task.run();
            }
        });
        job.setStartTime(System.currentTimeMillis() + delay);
        job.setDelay(delay);

        activeJobs.put(job.getJobId(), job);
        trigger.queue.offer(job);
        trigger.wakeUp();

        return job.getJobId();
    }

    /**
     * 调度Cron表达式任务
     */
    public String scheduleCron(Runnable task, String cronExpression) {
        CancellableJob job = new CancellableJob();
        job.setTask(() -> {
            if (!job.isCancelled()) {
                task.run();
                // 重新调度下一次执行
                rescheduleCronJob(job);
            }
        });
        job.setCronExpression(cronExpression);

        // 计算首次执行时间
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextExecution = SimpleCronParser.getNextExecutionTime(cronExpression, now);
        if (nextExecution != null) {
            job.setStartTime(nextExecution.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
            activeJobs.put(job.getJobId(), job);
            trigger.queue.offer(job);
            trigger.wakeUp();
        }

        return job.getJobId();
    }

    /**
     * 取消任务
     */
    public boolean cancelJob(String jobId) {
        CancellableJob job = activeJobs.remove(jobId);
        if (job != null) {
            job.cancel();
            return true;
        }
        return false;
    }

    /**
     * 获取所有活跃任务
     */
    public java.util.Set<String> getActiveJobIds() {
        return activeJobs.keySet();
    }

    /**
     * 重新调度Cron任务
     */
    private void rescheduleCronJob(CancellableJob job) {
        if (!job.isCancelled() && job.getCronExpression() != null) {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime nextExecution = SimpleCronParser.getNextExecutionTime(job.getCronExpression(), now);
            if (nextExecution != null) {
                job.setStartTime(nextExecution.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
                trigger.queue.offer(job);
                trigger.wakeUp();
            }
        }
    }

    // 触发器内部类
    class Trigger {
        PriorityBlockingQueue<CancellableJob> queue = new PriorityBlockingQueue<>();
        Thread thread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    while (queue.isEmpty()) {
                        LockSupport.park();
                        if (Thread.currentThread().isInterrupted()) {
                            return;
                        }
                    }

                    CancellableJob latelyJob = queue.peek();
                    long currentTime = System.currentTimeMillis();

                    if (latelyJob != null && latelyJob.getStartTime() <= currentTime) {
                        latelyJob = queue.poll();
                        if (latelyJob != null && !latelyJob.isCancelled()) {
                            executorService.execute(latelyJob::execute);

                            // 如果是周期性任务且未被取消，重新加入队列
                            if (latelyJob.getDelay() > 0 && !latelyJob.isCancelled()) {
                                CancellableJob nextJob = new CancellableJob();
                                nextJob.setTask(latelyJob.getTask());
                                nextJob.setDelay(latelyJob.getDelay());
                                nextJob.setStartTime(System.currentTimeMillis() + latelyJob.getDelay());
                                nextJob.setJobId(latelyJob.getJobId());
                                activeJobs.put(nextJob.getJobId(), nextJob);
                                queue.offer(nextJob);
                            }
                        }
                    } else if (latelyJob != null) {
                        LockSupport.parkUntil(latelyJob.getStartTime());
                    }
                } catch (Exception e) {
                    System.err.println("触发器执行异常: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });

        {
            thread.start();
            System.out.println("增强触发器启动了");
        }

        void wakeUp() {
            LockSupport.unpark(thread);
        }

        void shutdown() {
            thread.interrupt();
        }
    }

    /**
     * 关闭调度服务
     */
    public void shutdown() {
        trigger.shutdown();
        executorService.shutdown();
        activeJobs.clear();
    }
}
