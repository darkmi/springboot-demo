package com.darkmi.springboot.springshell.service;

import com.darkmi.springboot.springshell.domain.User;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户服务：命令层只依赖它，查询与写入逻辑收在一处。
 * 演示用内存 Map，重启即丢；生产环境换成数据库或 Redis。
 */
@Service
public class UserService {

    /** LinkedHashMap 保证 list 输出顺序与插入顺序一致，方便对照测试结果 */
    private final Map<String, User> users = new LinkedHashMap<>();

    public UserService() {
        // 预置账号，避免首次 user list 为空，测试时少敲一条 add
        users.put("admin", new User("admin", "admin"));
    }

    public List<User> list() {
        return List.copyOf(users.values());
    }

    public User add(String name, String role) {
        // 1. 唯一性在服务层判定：Bean Validation 管格式，重复键必须自己拦
        if (users.containsKey(name)) {
            throw new IllegalArgumentException("用户已存在：" + name);
        }
        // 2. 角色不识别时回落到 viewer，避免脏数据进表
        String normalizedRole = switch (role) {
            case "admin", "ops" -> role;
            default -> "viewer";
        };
        User user = new User(name, normalizedRole);
        users.put(name, user);
        return user;
    }

}
