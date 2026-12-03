package com.itheima.reggie.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单
 */
@Data
@TableName("orders")
public class Order implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String number;

    /** 1待付款 2待接单 3已接单 4派送中 5已完成 6已取消 */
    private Integer status;

    private LocalDateTime orderTime;

    private Integer payMethod;

    private Integer payStatus;

    private BigDecimal amount;

    private String phone;

    private String address;

    private String userName;

    private String consignee;
}
