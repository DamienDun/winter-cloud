package com.winter.cloud.common.core.utils;

import com.github.pagehelper.PageHelper;
import com.winter.cloud.common.core.utils.sql.SqlUtil;
import com.winter.cloud.common.core.web.page.PageDomain;
import com.winter.cloud.common.core.web.page.TableSupport;

/**
 * 分页工具类
 *
 * @author ruoyi
 */
public class PageUtils extends PageHelper
{
    /**
     * 设置请求分页数据（从 query/form 参数读取 pageNum/pageSize）
     */
    public static void startPage()
    {
        PageDomain pageDomain = TableSupport.buildPageRequest();
        startPage(pageDomain.getPageNum(), pageDomain.getPageSize(), pageDomain.getOrderBy(), pageDomain.getReasonable());
    }

    /**
     * 设置请求分页数据（JSON Body 等场景显式传入页码）
     */
    public static void startPage(Integer pageNum, Integer pageSize)
    {
        startPage(pageNum, pageSize, null, null);
    }

    private static void startPage(Integer pageNum, Integer pageSize, String orderByColumn, Boolean reasonable)
    {
        int num = pageNum == null || pageNum <= 0 ? 1 : pageNum;
        int size = pageSize == null || pageSize <= 0 ? 10 : pageSize;
        String orderBy = SqlUtil.escapeOrderBySql(orderByColumn);
        PageHelper.startPage(num, size, orderBy).setReasonable(reasonable);
    }

    /**
     * 清理分页的线程变量
     */
    public static void clearPage()
    {
        PageHelper.clearPage();
    }
}
