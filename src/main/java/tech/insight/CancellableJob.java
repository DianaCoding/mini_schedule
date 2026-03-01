package tech.insight;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 可中断的Job类，支持普通延迟执行和Cron表达式
 * @author: pengminwan
 * @CreateTime: 2026-03-01  11:58
 */
public class CancellableJob implements Comparable<CancellableJob> {
    private Runnable task;
    private long startTime;
    private long delay;
    private String cronExpression;
    private AtomicBoolean cancelled = new AtomicBoolean(false);
    private String jobId;

    public CancellableJob() {
        this.jobId = "job_" + System.currentTimeMillis();
    }

    public long getStartTime() {
        return startTime;
    }

    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }

    public Runnable getTask() {
        return task;
    }

    public void setTask(Runnable task) {
        this.task = task;
    }

    public long getDelay() {
        return delay;
    }

    public void setDelay(long delay) {
        this.delay = delay;
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }

    public boolean isCancelled() {
        return cancelled.get();
    }

    public void cancel() {
        this.cancelled.set(true);
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    /**
     * 执行任务，检查是否被取消
     */
    public void execute() {
        if (!cancelled.get() && task != null) {
            try {
                task.run();
            } catch (Exception e) {
                System.err.println("任务执行异常: " + e.getMessage());
            }
        }
    }

    @Override
    public int compareTo(CancellableJob o) {
        return Long.compare(this.startTime, o.startTime);
    }

    @Override
    public String toString() {
        return "CancellableJob{" +
                "jobId='" + jobId + '\'' +
                ", startTime=" + startTime +
                ", delay=" + delay +
                ", cronExpression='" + cronExpression + '\'' +
                ", cancelled=" + cancelled.get() +
                '}';
    }
}
