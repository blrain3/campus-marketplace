package com.campus.marketplace.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.marketplace.common.BizException;
import com.campus.marketplace.common.JwtUtil;
import com.campus.marketplace.dto.AuthDto;
import com.campus.marketplace.entity.CreditLog;
import com.campus.marketplace.entity.SysUser;
import com.campus.marketplace.mapper.CreditLogMapper;
import com.campus.marketplace.mapper.SysUserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final CreditLogMapper creditLogMapper;
    private final BCryptPasswordEncoder encoder;
    private final JwtUtil jwtUtil;

    public AuthService(SysUserMapper userMapper, CreditLogMapper creditLogMapper,
                       BCryptPasswordEncoder encoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.creditLogMapper = creditLogMapper;
        this.encoder = encoder;
        this.jwtUtil = jwtUtil;
    }

    public Map<String, Object> register(AuthDto.RegisterReq req, String clientHash) {
        SysUser u = new SysUser();
        u.setUsername(req.username());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setNickname(req.nickname());
        u.setStudentNo(req.studentNo());
        u.setPhone(req.phone());
        u.setEmail(req.email());
        u.setCreditScore(100);
        u.setStatus("active");
        u.setRole("user");
        u.setIsDeleted(0);
        try {
            userMapper.insert(u);
        } catch (DuplicateKeyException e) {
            String msg = String.valueOf(e.getMostSpecificCause().getMessage());
            if (msg.contains("uk_user_username")) throw BizException.conflict("用户名已存在");
            if (msg.contains("uk_user_student_no")) throw BizException.conflict("学号已注册");
            if (msg.contains("uk_user_phone")) throw BizException.conflict("手机号已注册");
            throw BizException.conflict("账号信息重复");
        }
        return userBrief(u);
    }

    public Map<String, Object> login(AuthDto.LoginReq req) {
        SysUser u = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.username()));
        if (u == null || !encoder.matches(req.password(), u.getPasswordHash())) {
            throw new BizException(401, "用户名或密码错误");
        }
        if ("frozen".equals(u.getStatus())) {
            throw BizException.forbidden("账号已被冻结，禁止登录");
        }
        SysUser patch = new SysUser();
        patch.setUserId(u.getUserId());
        patch.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(patch);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("token", jwtUtil.create(u.getUserId(), u.getRole()));
        resp.put("userId", u.getUserId());
        resp.put("nickname", u.getNickname());
        resp.put("role", u.getRole());
        resp.put("creditScore", u.getCreditScore());
        return resp;
    }

    public Map<String, Object> me(Long userId) {
        SysUser u = userMapper.selectById(userId);
        if (u == null) throw BizException.notFound("用户不存在");
        Map<String, Object> m = userBrief(u);
        m.put("creditScore", u.getCreditScore());
        m.put("status", u.getStatus());
        return m;
    }

    public IPage<CreditLog> creditLogs(Long userId, int page, int size) {
        return creditLogMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<CreditLog>()
                        .eq(CreditLog::getUserId, userId)
                        .orderByDesc(CreditLog::getCreatedAt));
    }

    private Map<String, Object> userBrief(SysUser u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userId", u.getUserId());
        m.put("username", u.getUsername());
        m.put("nickname", u.getNickname());
        m.put("studentNo", u.getStudentNo());
        m.put("role", u.getRole());
        m.put("creditScore", u.getCreditScore());
        return m;
    }
}
