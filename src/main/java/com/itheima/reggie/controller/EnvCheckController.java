package com.itheima.reggie.controller;

import com.itheima.reggie.common.R;
import com.itheima.reggie.mapper.EmployeeMapper;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 环境自检接口：验证 Web 容器、MyBatis-Plus 与 MySQL 数据源是否连通
 */
@RestController
@RequestMapping("/env")
public class EnvCheckController {

    @Resource
    private EmployeeMapper employeeMapper;

    @GetMapping("/check")
    public R<Map<String, Object>> check() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("应用", "reggie");
        data.put("端口", 8080);
        data.put("数据库", "reggie@localhost:3306");
        data.put("员工表记录数", employeeMapper.selectCount(null));
        data.put("检查时间", LocalDateTime.now());
        return R.success(data);
    }
}
