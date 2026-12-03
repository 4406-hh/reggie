package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.reggie.common.R;
import com.itheima.reggie.entity.User;
import com.itheima.reggie.mapper.UserMapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Random;

/**
 * 用户端 Controller
 */
@Slf4j
@RestController
@RequestMapping("/user")
public class UserController {

    private static final Random RANDOM = new Random();

    @Resource
    private UserMapper userMapper;

    /**
     * 发送手机验证码。验证码只打印到控制台模拟短信，不返回给前端。
     */
    @PostMapping("/sendCode")
    public R<String> sendCode(@RequestBody Map<String, String> body, HttpSession session) {
        String phone = body.get("phone");
        if (phone == null || !phone.matches("^1\\d{10}$")) {
            return R.error("请输入正确的手机号");
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        session.setAttribute("userCode:" + phone, code);
        log.info("向手机号 {} 发送验证码：{}", phone, code);

        return R.success("验证码已发送");
    }

    /**
     * 手机号 + 验证码登录，手机号不存在时自动注册
     */
    @PostMapping("/login")
    public R<User> login(@RequestBody Map<String, String> body, HttpSession session) {
        String phone = body.get("phone");
        String code = body.get("code");
        if (phone == null || !phone.matches("^1\\d{10}$")) {
            return R.error("请输入正确的手机号");
        }
        if (code == null || code.isBlank()) {
            return R.error("请输入验证码");
        }

        Object cachedCode = session.getAttribute("userCode:" + phone);
        if (cachedCode == null) {
            return R.error("请先获取验证码");
        }
        if (!cachedCode.toString().equals(code)) {
            return R.error("验证码错误");
        }
        session.removeAttribute("userCode:" + phone);

        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
        if (user == null) {
            user = new User();
            user.setPhone(phone);
            user.setName("用户" + phone.substring(phone.length() - 4));
            user.setCreateTime(LocalDateTime.now());
            userMapper.insert(user);
        }

        session.setAttribute("user", user.getId());
        return R.success(user);
    }
}
