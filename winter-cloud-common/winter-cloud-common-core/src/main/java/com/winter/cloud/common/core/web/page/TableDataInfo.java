package com.winter.cloud.common.core.web.page;

import com.winter.cloud.common.core.constant.HttpStatus;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 表格分页数据对象（total 统一为 int，避免前后端与序列化类型不一致）
 *
 * @author ruoyi
 */
public class TableDataInfo implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 总记录数 */
    private int total;

    /** 列表数据 */
    private List<?> rows;

    /** 消息状态码 */
    private int code;

    /** 消息内容 */
    private String msg;

    public TableDataInfo()
    {
    }

    public TableDataInfo(List<?> list, int total)
    {
        this.rows = list;
        this.total = total;
    }

    /**
     * 成功分页：rows + total（Number/字符串均可，超出 int 时截断到 Integer.MAX_VALUE）
     */
    public static TableDataInfo success(List<?> rows, Object total)
    {
        TableDataInfo rsp = new TableDataInfo();
        rsp.setCode(HttpStatus.SUCCESS);
        rsp.setMsg("查询成功");
        rsp.setRows(rows == null ? Collections.emptyList() : rows);
        rsp.setTotal(resolveTotal(total));
        return rsp;
    }

    /**
     * 适配常见 pageMap：{"rows": List, "total": Number}
     */
    @SuppressWarnings("unchecked")
    public static TableDataInfo success(Map<String, ?> page)
    {
        if (page == null)
        {
            return success(Collections.emptyList(), 0);
        }
        Object rows = page.get("rows");
        if (rows == null)
        {
            rows = page.get("data");
        }
        Object total = page.get("total");
        if (total == null)
        {
            total = page.get("recordsTotal");
        }
        List<?> list = rows instanceof List ? (List<?>) rows : Collections.emptyList();
        return success(list, total);
    }

    public static TableDataInfo error(String message)
    {
        TableDataInfo rsp = new TableDataInfo();
        rsp.setCode(HttpStatus.ERROR);
        rsp.setMsg(message);
        rsp.setRows(Collections.emptyList());
        rsp.setTotal(0);
        return rsp;
    }

    /** PageHelper/XXL 等返回 long 时安全落到 int */
    public static int resolveTotal(Object total)
    {
        if (total == null)
        {
            return 0;
        }
        long value;
        if (total instanceof Number)
        {
            value = ((Number) total).longValue();
        }
        else
        {
            String text = String.valueOf(total).trim();
            if (text.isEmpty())
            {
                return 0;
            }
            value = Long.parseLong(text);
        }
        if (value <= 0L)
        {
            return 0;
        }
        if (value >= Integer.MAX_VALUE)
        {
            return Integer.MAX_VALUE;
        }
        return (int) value;
    }

    public int getTotal()
    {
        return total;
    }

    public void setTotal(int total)
    {
        this.total = total;
    }

    public List<?> getRows()
    {
        return rows;
    }

    public void setRows(List<?> rows)
    {
        this.rows = rows;
    }

    public int getCode()
    {
        return code;
    }

    public void setCode(int code)
    {
        this.code = code;
    }

    public String getMsg()
    {
        return msg;
    }

    public void setMsg(String msg)
    {
        this.msg = msg;
    }
}
