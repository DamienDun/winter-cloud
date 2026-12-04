package com.winter.cloud.common.core.utils;

import org.apache.commons.lang3.time.DateFormatUtils;

import java.lang.management.ManagementFactory;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.*;
import java.time.temporal.WeekFields;
import java.util.*;

/**
 * 时间工具类（对齐 winter-common / portal-server DateUtil 能力，保留 RuoYi 原有方法）
 *
 * @author ruoyi
 */
public class DateUtils extends org.apache.commons.lang3.time.DateUtils {
    public static final String YYYY = "yyyy";

    public static final String YYYY_MM = "yyyy-MM";

    public static final String YYYY_MM_DD = "yyyy-MM-dd";

    public static final String YYYYMMDDHHMMSS = "yyyyMMddHHmmss";

    public static final String YYYY_MM_DD_HH_MM_SS = "yyyy-MM-dd HH:mm:ss";

    public static final String YYYY_MM_DD_T_HH_MM_SS_SSS = "yyyy-MM-dd'T'hh:mm:ss.SSS";

    public static final String YYYY_MM_DD_T_HH_MM_SS_SSSZ = "yyyy-MM-dd'T'hh:mm:ss.SSS'Z'";

    /** yyyy/MM/dd */
    public static final String YYYYMMDD_DIAGONAL = "yyyy/MM/dd";

    /** HH:mm:ss */
    public static final String HHMMSS = "HH:mm:ss";

    /** yyyyMMdd */
    public static final String YYYYMMDD = "yyyyMMdd";

    private static final String[] parsePatterns = {
        "yyyy-MM-dd", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM",
        "yyyy/MM/dd", "yyyy/MM/dd HH:mm:ss", "yyyy/MM/dd HH:mm", "yyyy/MM",
        "yyyy.MM.dd", "yyyy.MM.dd HH:mm:ss", "yyyy.MM.dd HH:mm", "yyyy.MM",
        YYYY_MM_DD_T_HH_MM_SS_SSS, YYYY_MM_DD_T_HH_MM_SS_SSSZ
    };

    /**
     * 获取当前Date型日期
     *
     * @return Date() 当前日期
     */
    public static Date getNowDate() {
        return new Date();
    }

    /**
     * 获取当前日期, 默认格式为yyyy-MM-dd
     *
     * @return String
     */
    public static String getDate() {
        return dateTimeNow(YYYY_MM_DD);
    }

    public static final String getTime() {
        return dateTimeNow(YYYY_MM_DD_HH_MM_SS);
    }

    public static final String dateTimeNow() {
        return dateTimeNow(YYYYMMDDHHMMSS);
    }

    public static final String dateTimeNow(final String format) {
        return parseDateToStr(format, new Date());
    }

    public static final String dateTime(final Date date) {
        return parseDateToStr(YYYY_MM_DD, date);
    }

    public static final String parseDateToStr(final String format, final Date date) {
        return new SimpleDateFormat(format).format(date);
    }

    public static final Date dateTime(final String format, final String ts) {
        try {
            return new SimpleDateFormat(format).parse(ts);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 日期路径 即年/月/日 如2018/08/08
     */
    public static final String datePath() {
        Date now = new Date();
        return DateFormatUtils.format(now, "yyyy/MM/dd");
    }

    /**
     * 日期路径 即年/月/日 如20180808
     */
    public static final String dateTime() {
        Date now = new Date();
        return DateFormatUtils.format(now, "yyyyMMdd");
    }

    /**
     * 日期型字符串转化为日期 格式
     */
    public static Date parseDate(Object str) {
        if (str == null) {
            return null;
        }
        try {
            return parseDate(str.toString(), parsePatterns);
        } catch (ParseException e) {
            return null;
        }
    }

    /**
     * 获取服务器启动时间
     */
    public static Date getServerStartDate() {
        long time = ManagementFactory.getRuntimeMXBean().getStartTime();
        return new Date(time);
    }

    /**
     * 计算相差天数
     */
    public static int differentDaysByMillisecond(Date date1, Date date2) {
        return Math.abs((int) ((date2.getTime() - date1.getTime()) / (1000 * 3600 * 24)));
    }

    /**
     * 计算时间差
     *
     * @param endDate   最后时间
     * @param startTime 开始时间
     * @return 时间差（天/小时/分钟）
     */
    public static String timeDistance(Date endDate, Date startTime) {
        long nd = 1000 * 24 * 60 * 60;
        long nh = 1000 * 60 * 60;
        long nm = 1000 * 60;
        long diff = endDate.getTime() - startTime.getTime();
        long day = diff / nd;
        long hour = diff % nd / nh;
        long min = diff % nd % nh / nm;
        return day + "天" + hour + "小时" + min + "分钟";
    }

    /**
     * 计算相差秒数
     */
    public static long timeDistanceSecond(Date endDate, Date nowDate) {
        return (endDate.getTime() - nowDate.getTime()) / 1000;
    }

    /**
     * 计算两个时间差多少小时
     */
    public static Integer timeDistanceHour(Date endDate, Date nowDate) {
        long nh = 1000 * 60 * 60;
        long diff = endDate.getTime() - nowDate.getTime();
        long hour = diff / nh;
        return Integer.valueOf(String.valueOf(hour));
    }

    /**
     * LocalDateTime ==> Date
     */
    public static Date toDate(LocalDateTime temporalAccessor) {
        ZonedDateTime zdt = temporalAccessor.atZone(ZoneId.systemDefault());
        return Date.from(zdt.toInstant());
    }

    /**
     * LocalDate ==> Date
     */
    public static Date toDate(LocalDate temporalAccessor) {
        LocalDateTime localDateTime = LocalDateTime.of(temporalAccessor, LocalTime.of(0, 0, 0));
        ZonedDateTime zdt = localDateTime.atZone(ZoneId.systemDefault());
        return Date.from(zdt.toInstant());
    }

    /**
     * 获取指定日期的开始时间
     *
     * @param date 本地时间
     * @return 返回指定日期的 00:00:00.0000000
     */
    public static LocalDateTime getDayBeginLocalDateTime(Date date) {
        return getDayBeginLocalDateTime(toLocalDateTime(date));
    }

    /**
     * 获取指定日期的开始时间
     *
     * @param localDateTime 本地时间
     * @return 返回指定日期的 00:00:00.0000000
     */
    public static LocalDateTime getDayBeginLocalDateTime(LocalDateTime localDateTime) {
        return LocalDateTime.of(localDateTime.getYear(), localDateTime.getMonth(), localDateTime.getDayOfMonth(),
            0, 0, 0, 0);
    }

    /**
     * 获取指定日期的结束时间
     *
     * @param date 本地时间
     * @return 返回指定日期的 23:59:59.999999999
     */
    public static LocalDateTime getDayEndLocalDateTime(Date date) {
        return getDayEndLocalDateTime(toLocalDateTime(date));
    }

    /**
     * 获取指定日期的结束时间
     *
     * @param localDateTime 本地时间
     * @return 返回指定日期的 23:59:59.999999999
     */
    public static LocalDateTime getDayEndLocalDateTime(LocalDateTime localDateTime) {
        return LocalDateTime.of(localDateTime.getYear(), localDateTime.getMonth(), localDateTime.getDayOfMonth(),
            23, 59, 59, 999999999);
    }

    /**
     * 获取指定日期的开始时间
     *
     * @param date 本地时间
     * @return 返回指定日期的 00:00:00.0000000
     */
    public static Date getDayBeginDateTime(Date date) {
        return from(getDayBeginLocalDateTime(date));
    }

    /**
     * 获取指定日期的结束时间
     *
     * @param date 本地时间
     * @return 返回指定日期的 23:59:59.999999999
     */
    public static Date getDayEndDateTime(Date date) {
        return from(getDayEndLocalDateTime(date));
    }

    /**
     * 获取指定时间的结束时间。
     * 区别于 getDayEndDateTime：本方法毫秒为 0（23:59:59.000），避免写入数据库时因 999ms 进位到次日。
     *
     * @param date 日期
     * @return 当日 23:59:59.000
     */
    public static Date getEndTime(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }

    /**
     * Date ==> LocalDateTime
     *
     * @param date 日期
     * @return LocalDateTime
     */
    public static LocalDateTime toLocalDateTime(Date date) {
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }

    /**
     * LocalDateTime ==> Date（与 toDate 等价，兼容 winter-common 调用）
     *
     * @param localDateTime 本地日期时间
     * @return Date
     */
    public static Date from(LocalDateTime localDateTime) {
        ZoneId zone = ZoneId.systemDefault();
        return Date.from(localDateTime.atZone(zone).toInstant());
    }

    /**
     * 本地日期时间解析
     *
     * @param dateString 日期字符串
     * @return LocalDateTime
     */
    public static LocalDateTime parseLocalDateTime(String dateString) {
        Date date = parseDate(dateString);
        if (date == null) {
            return null;
        }
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 获取昨天（yyyy-MM-dd）
     *
     * @return 昨天日期字符串
     */
    public static String getYesterdayStr() {
        return DateUtils.dateTime(getYesterday());
    }

    /**
     * 获取昨天
     *
     * @return 昨天 Date
     */
    public static Date getYesterday() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, -1);
        return calendar.getTime();
    }

    /**
     * 获取本周的周一
     *
     * @param format 格式
     * @return 格式化后的周一
     */
    public static String getMondayOfThisWeek(String format) {
        Calendar c = Calendar.getInstance();
        int dayOfWeek = c.get(Calendar.DAY_OF_WEEK) - 1;
        if (dayOfWeek == 0) {
            dayOfWeek = 7;
        }
        c.add(Calendar.DATE, -dayOfWeek + 1);
        return parseDateToStr(format, c.getTime());
    }

    /**
     * 获取指定日期的周一
     *
     * @param date   日期
     * @param format 格式
     * @return 格式化后的周一
     */
    public static String getMondayOfWeek(Date date, String format) {
        Calendar c = Calendar.getInstance();
        c.setTime(date);
        int dayOfWeek = c.get(Calendar.DAY_OF_WEEK) - 1;
        if (dayOfWeek == 0) {
            dayOfWeek = 7;
        }
        c.add(Calendar.DATE, -dayOfWeek + 1);
        return parseDateToStr(format, c.getTime());
    }

    /**
     * 获取当月的第一天
     *
     * @param format 格式
     * @return 格式化后的月初
     */
    public static String getFirstDayOfThisMonth(String format) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH, 1);
        return parseDateToStr(format, c.getTime());
    }

    /**
     * 获取指定时间的月第一天
     *
     * @param date   日期
     * @param format 格式
     * @return 格式化后的月初
     */
    public static String getFirstDayOfMonth(Date date, String format) {
        Calendar c = Calendar.getInstance();
        c.setTime(date);
        c.set(Calendar.DAY_OF_MONTH, 1);
        return parseDateToStr(format, c.getTime());
    }

    /**
     * 获取当年的1月1号
     *
     * @param format 格式
     * @return 格式化后的年初
     */
    public static String getFirstDayOfThisYear(String format) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.MONTH, 0);
        c.set(Calendar.DAY_OF_MONTH, 1);
        return parseDateToStr(format, c.getTime());
    }

    /**
     * 获取前一天（按日期截断到天）
     *
     * @param fromDate 基准日期
     * @return 前一天
     */
    public static Date getYesterday(Date fromDate) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(fromDate);
        calendar.add(Calendar.DAY_OF_MONTH, -1);
        return parseDate(dateTime(calendar.getTime()));
    }

    /**
     * 获取下一天（按日期截断到天）
     *
     * @param fromDate 基准日期
     * @return 下一天
     */
    public static Date getNextDay(Date fromDate) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(fromDate);
        calendar.add(Calendar.DAY_OF_MONTH, 1);
        return parseDate(dateTime(calendar.getTime()));
    }

    /**
     * 查询近几天的日期（含 fromDate，按时间正序）
     *
     * @param fromDate 结束日
     * @param days     天数
     * @return 日期列表
     */
    public static List<Date> lastDays(Date fromDate, int days) {
        List<Date> dateList = new ArrayList<>(days);
        Date beginDate = fromDate;
        while (days > 0) {
            dateList.add(beginDate);
            beginDate = getYesterday(beginDate);
            days--;
        }
        Collections.reverse(dateList);
        return dateList;
    }

    /**
     * 获得指定日期是所在年份的第几周
     *
     * @param date                   指定日期
     * @param minimalDaysInFirstWeek 第一周的最小天数，从1到7
     * @return 周序号
     */
    public static int weekOfYear(Date date, int minimalDaysInFirstWeek) {
        LocalDateTime currentDate = toLocalDateTime(sunday(date));
        WeekFields weekFields = WeekFields.of(DayOfWeek.SUNDAY, minimalDaysInFirstWeek);
        return currentDate.get(weekFields.weekOfYear());
    }

    /**
     * 获取本周的周一
     *
     * @param date 日期
     * @return 周一
     */
    public static Date monday(Date date) {
        Calendar c = Calendar.getInstance();
        c.setTime(parseDate(dateTime(date)));
        int dayOfWeek = c.get(Calendar.DAY_OF_WEEK) - 1;
        if (dayOfWeek == 0) {
            dayOfWeek = 7;
        }
        c.add(Calendar.DATE, -dayOfWeek + 1);
        return c.getTime();
    }

    /**
     * 上周周一
     *
     * @param date 日期
     * @return 上周周一
     */
    public static Date lastWeekMonday(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(monday(date));
        cal.add(Calendar.DATE, -7);
        return cal.getTime();
    }

    /**
     * 下周周一
     *
     * @param date 日期
     * @return 下周周一
     */
    public static Date nextWeekMonday(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(monday(date));
        cal.add(Calendar.DATE, 7);
        return cal.getTime();
    }

    /**
     * 获取本周的周日
     *
     * @param date 日期
     * @return 周日
     */
    public static Date sunday(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(monday(date));
        cal.add(Calendar.DATE, 6);
        return cal.getTime();
    }

    /**
     * 上周周日
     *
     * @param date 日期
     * @return 上周周日
     */
    public static Date lastWeekSunday(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(monday(date));
        cal.add(Calendar.DATE, -1);
        return cal.getTime();
    }

    /**
     * 下周周日
     *
     * @param date 日期
     * @return 下周周日
     */
    public static Date nextWeekSunday(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(monday(date));
        cal.add(Calendar.DATE, 13);
        return cal.getTime();
    }

    /**
     * 获取上个月第一天
     *
     * @param fromDate 基准日期
     * @return 上月第一天
     */
    public static Date getLastMonthFirstDay(Date fromDate) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(fromDate);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.add(Calendar.MONTH, -1);
        return parseDate(dateTime(cal.getTime()));
    }

    /**
     * 获取下个月第一天
     *
     * @param fromDate 基准日期
     * @return 下月第一天
     */
    public static Date getNextMonthFirstDay(Date fromDate) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(fromDate);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.add(Calendar.MONTH, 1);
        return parseDate(dateTime(cal.getTime()));
    }

    /**
     * 获取下个月最后一天
     *
     * @param fromDate 基准日期
     * @return 下月最后一天
     */
    public static Date getNextMonthEndDay(Date fromDate) {
        return getMonthEndDay(getNextMonthFirstDay(fromDate));
    }

    /**
     * 获取下年最后一天
     *
     * @param fromDate 基准日期
     * @return 下年 12-31
     */
    public static Date getNextYearEndDay(Date fromDate) {
        return parseDate(year(fromDate) + 1 + "-12-31");
    }

    /**
     * 获取当月最后一天
     *
     * @param fromDate 基准日期
     * @return 当月最后一天
     */
    public static Date getMonthEndDay(Date fromDate) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(fromDate);
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        return parseDate(dateTime(cal.getTime()));
    }

    /**
     * 获取当月第一天
     *
     * @param fromDate 基准日期
     * @return 当月第一天
     */
    public static Date getMonthFirstDay(Date fromDate) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(fromDate);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        return parseDate(dateTime(cal.getTime()));
    }

    /**
     * 获取本年第一天
     *
     * @param fromDate 基准日期
     * @return 本年第一天
     */
    public static Date getYearFirstDay(Date fromDate) {
        return parseDate(year(fromDate) + "-01-01");
    }

    /**
     * 获取本年最后一天
     *
     * @param fromDate 基准日期
     * @return 本年最后一天
     */
    public static Date getYearEndDay(Date fromDate) {
        return parseDate(year(fromDate) + "-12-31");
    }

    /**
     * 获取指定年月的最后一天
     *
     * @param year  年
     * @param month 月（1-12）
     * @return 月末
     */
    public static Date getMonthEndDay(int year, int month) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month - 1);
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        return parseDate(dateTime(cal.getTime()));
    }

    /**
     * 获取指定年月的第一天
     *
     * @param year  年
     * @param month 月（1-12）
     * @return 月初
     */
    public static Date getMonthFirstDay(int year, int month) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month - 1);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        return parseDate(dateTime(cal.getTime()));
    }

    /**
     * 获取周几：周一返回 1，周日返回 7
     *
     * @param date 时间
     * @return 1-7
     */
    public static int dayOfWeek(Date date) {
        return toLocalDateTime(date).getDayOfWeek().getValue();
    }

    /**
     * 获取第几月（1-12）
     *
     * @param date 时间
     * @return 月份
     */
    public static int month(Date date) {
        return toCalendar(date).get(Calendar.MONTH) + 1;
    }

    /**
     * 获取年份
     *
     * @param date 时间
     * @return 年份
     */
    public static int year(Date date) {
        return toCalendar(date).get(Calendar.YEAR);
    }

    /**
     * 本月第几天
     *
     * @param date 时间
     * @return 日
     */
    public static int dayOfMonth(Date date) {
        return toCalendar(date).get(Calendar.DAY_OF_MONTH);
    }

    /**
     * 获得指定日期是所在年份的第几周。
     * 跨年不足一周的不算当年第一周，而是算上年的最后一周。
     *
     * @param date 指定日期
     * @return 周序号
     */
    public static int weekOfYear(Date date) {
        return weekOfYear(date, 7);
    }
}
