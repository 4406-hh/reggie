package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.reggie.common.R;
import com.itheima.reggie.entity.Employee;
import com.itheima.reggie.service.EmployeeService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 员工管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/employee")
public class EmployeeController {

    private static final int MAX_FAIL_TIMES = 5;
    private static final long FAIL_WINDOW_MS = 5 * 60 * 1000L;
    private static final long LOCK_MS = 5 * 60 * 1000L;

    @Autowired
    private EmployeeService employeeService;

    private final Map<String, FailRecord> failRecords = new ConcurrentHashMap<>();

    /**
     * 员工登录
     */
    @PostMapping("/login")
    public R<Employee> login(HttpServletRequest request, @RequestBody Employee employee) {
        String username = employee.getUsername();
        if (username == null || username.isBlank()) {
            return R.error("用户名不能为空");
        }

        // 0. 锁定检查：5 分钟内失败 5 次后锁定 5 分钟
        if (isLocked(username)) {
            return R.error("登录失败次数过多，账号已锁定，请 5 分钟后再试");
        }

        // 1. 将页面提交的密码进行 md5 加密处理
        String password = employee.getPassword();
        password = DigestUtils.md5DigestAsHex(password.getBytes());

        // 2. 根据用户名查询数据库
        LambdaQueryWrapper<Employee> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Employee::getUsername, username);
        Employee emp = employeeService.getOne(queryWrapper);

        // 3. 没有查询到则返回登录失败结果
        if (emp == null) {
            recordFailure(username);
            return R.error("登录失败");
        }

        // 4. 密码比对，不一致则返回登录失败结果
        if (!emp.getPassword().equals(password)) {
            recordFailure(username);
            return R.error("登录失败");
        }

        // 5. 查看员工状态，如果为已禁用状态，则返回禁用结果
        if (emp.getStatus() == 0) {
            return R.error("账号已禁用");
        }

        // 6. 登录成功，清除失败次数，将员工 id 存入 Session 并返回登录成功结果
        failRecords.remove(username);
        request.getSession().setAttribute("employee", emp.getId());
        return R.success(emp);
    }

    private boolean isLocked(String username) {
        FailRecord record = failRecords.get(username);
        if (record == null) {
            return false;
        }
        synchronized (record) {
            long now = System.currentTimeMillis();
            if (record.lockUntil > now) {
                return true;
            }
            // 锁定已过期，重新计数
            if (record.lockUntil != 0) {
                failRecords.remove(username, record);
            }
            return false;
        }
    }

    private void recordFailure(String username) {
        FailRecord record = failRecords.computeIfAbsent(username, key -> new FailRecord());
        synchronized (record) {
            long now = System.currentTimeMillis();
            if (record.windowStart == 0 || now - record.windowStart > FAIL_WINDOW_MS) {
                record.windowStart = now;
                record.count = 0;
            }
            record.count++;
            if (record.count >= MAX_FAIL_TIMES) {
                record.lockUntil = now + LOCK_MS;
                log.warn("账号 {} 失败次数过多，已锁定 5 分钟", username);
            }
        }
    }

    private static class FailRecord {
        private int count;
        private long windowStart;
        private long lockUntil;
    }

    /**
     * 员工列表，供后台员工管理页展示
     */
    @GetMapping("/list")
    public R<List<Employee>> list() {
        List<Employee> employees = employeeService.list(
                new LambdaQueryWrapper<Employee>().orderByAsc(Employee::getId));
        employees.forEach(emp -> emp.setPassword(null));
        return R.success(employees);
    }

    /**
     * 查询当前登录员工，供后台首页展示登录人
     */
    @GetMapping("/info")
    public R<Employee> info(HttpServletRequest request) {
        Long empId = (Long) request.getSession().getAttribute("employee");
        Employee emp = employeeService.getById(empId);
        if (emp != null) {
            emp.setPassword(null);
        }
        return R.success(emp);
    }

    /**
     * 员工退出
     */
    @PostMapping("/logout")
    public R<String> logout(HttpServletRequest request) {
        request.getSession().removeAttribute("employee");
        return R.success("退出成功");
    }
}
