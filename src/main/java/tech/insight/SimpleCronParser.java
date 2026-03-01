package tech.insight;

import java.time.LocalDateTime;
import java.time.temporal.ChronoField;
import java.util.Arrays;
import java.util.List;

/**
 * 简单的Cron表达式解析器
 * 支持格式: 秒 分 时 日 月 周
 * @author: pengminwan
 */
public class SimpleCronParser {

    /**
     * 解析Cron表达式并计算下次执行时间
     * @param cronExpression Cron表达式
     * @param currentTime 当前时间
     * @return 下次执行时间
     */
    public static LocalDateTime getNextExecutionTime(String cronExpression, LocalDateTime currentTime) {
        if (cronExpression == null || cronExpression.trim().isEmpty()) {
            return null;
        }

        String[] parts = cronExpression.trim().split("\\s+");
        if (parts.length != 6) {
            throw new IllegalArgumentException("Cron表达式必须包含6个部分: 秒 分 时 日 月 周");
        }

        List<String> cronParts = Arrays.asList(parts);

        LocalDateTime nextTime = currentTime.plusSeconds(1);

        // 简化的Cron解析逻辑
        while (!matchesCron(nextTime, cronParts)) {
            nextTime = nextTime.plusSeconds(1);

            // 防止无限循环
            if (nextTime.isAfter(currentTime.plusYears(1))) {
                throw new RuntimeException("无法找到匹配的执行时间");
            }
        }

        return nextTime;
    }

    private static boolean matchesCron(LocalDateTime time, List<String> cronParts) {
        return matchesField(time.getSecond(), cronParts.get(0)) &&
               matchesField(time.getMinute(), cronParts.get(1)) &&
               matchesField(time.getHour(), cronParts.get(2)) &&
               matchesField(time.getDayOfMonth(), cronParts.get(3)) &&
               matchesField(time.getMonthValue(), cronParts.get(4)) &&
               matchesField(time.getDayOfWeek().getValue(), cronParts.get(5));
    }

    private static boolean matchesField(int value, String cronField) {
        if ("*".equals(cronField)) {
            return true;
        }

        // 处理逗号分隔的多个值
        if (cronField.contains(",")) {
            String[] values = cronField.split(",");
            for (String val : values) {
                if (matchesSingleValue(value, val.trim())) {
                    return true;
                }
            }
            return false;
        }

        return matchesSingleValue(value, cronField);
    }

    private static boolean matchesSingleValue(int value, String field) {
        if ("*".equals(field)) {
            return true;
        }

        try {
            // 处理具体数值
            if (field.matches("\\d+")) {
                return value == Integer.parseInt(field);
            }

            // 处理范围 (例如 1-5)
            if (field.contains("-")) {
                String[] range = field.split("-");
                int start = Integer.parseInt(range[0]);
                int end = Integer.parseInt(range[1]);
                return value >= start && value <= end;
            }

            // 处理步长 (例如 */5)
            if (field.startsWith("*/")) {
                int step = Integer.parseInt(field.substring(2));
                return value % step == 0;
            }

        } catch (NumberFormatException e) {
            // 忽略解析错误
        }

        return false;
    }
}
