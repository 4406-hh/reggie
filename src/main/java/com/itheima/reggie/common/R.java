package com.itheima.reggie.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用返回结果，服务端响应的数据最终都会封装成此对象
 */
@Data
public class R<T> implements Serializable {

    private Integer code; // 1成功，0其它失败

    private String msg;   // 错误信息

    private T data;       // 数据

    private Integer total; // 列表总数

    public static <T> R<T> success(T object) {
        R<T> r = new R<T>();
        r.data = object;
        r.code = 1;
        return r;
    }

    public static <T> R<T> error(String msg) {
        R<T> r = new R<T>();
        r.msg = msg;
        r.code = 0;
        return r;
    }
}
