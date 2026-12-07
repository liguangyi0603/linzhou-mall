package com.linzhou.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.linzhou.mall.common.exception.BusinessException;
import com.linzhou.mall.common.result.ResultCode;
import com.linzhou.mall.common.util.JwtUtil;
import com.linzhou.mall.common.util.PasswordUtil;
import com.linzhou.mall.dao.entity.User;
import com.linzhou.mall.dao.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 认证服务：注册、登录、验证码
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    /** 内存验证码存储（key -> code），课程设计够用 */
    private final Map<String, String> captchaStore = new ConcurrentHashMap<>();

    public Map<String, String> createCaptcha() {
        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 1000));
        String key = java.util.UUID.randomUUID().toString().replace("-", "");
        captchaStore.put(key, code);
        Map<String, String> map = new HashMap<>();
        map.put("key", key);
        map.put("code", code);
        return map;
    }

    public Map<String, Object> register(String username, String password, String nickname,
                                        String phone, String captchaKey, String captchaCode) {
        if (captchaKey == null || captchaCode == null) {
            throw new BusinessException("请填写验证码");
        }
        String expected = captchaStore.remove(captchaKey);
        if (expected == null || !expected.equals(captchaCode)) {
            throw new BusinessException("验证码错误或已失效");
        }
        Long count = userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(PasswordUtil.encrypt(password));
        user.setNickname(nickname == null || nickname.isBlank() ? username : nickname);
        user.setPhone(phone == null ? "" : phone);
        user.setRole("USER");
        user.setStatus(1);
        user.setAvatar("");
        userMapper.insert(user);
        return buildLoginResult(user);
    }

    public Map<String, Object> login(String username, String password) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        if (user == null || !PasswordUtil.matches(password, user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }
        return buildLoginResult(user);
    }

    public User profile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        user.setPassword(null);
        return user;
    }

    private Map<String, Object> buildLoginResult(User user) {
        String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        Map<String, Object> info = new HashMap<>();
        info.put("id", user.getId());
        info.put("username", user.getUsername());
        info.put("nickname", user.getNickname());
        info.put("role", user.getRole());
        info.put("avatar", user.getAvatar());
        info.put("phone", user.getPhone());
        data.put("user", info);
        return data;
    }
}