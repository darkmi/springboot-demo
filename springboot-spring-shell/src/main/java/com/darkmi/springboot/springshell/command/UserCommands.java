package com.darkmi.springboot.springshell.command;

import com.darkmi.springboot.springshell.domain.User;
import com.darkmi.springboot.springshell.service.UserService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.CommandGroup;
import org.springframework.shell.core.command.annotation.Option;

import java.util.stream.Collectors;

/**
 * 用户管理命令：list 查询、add 新增。
 * 构造器注入 UserService，命令方法与 Web 层共用同一套业务。
 */
@CommandGroup(prefix = "user", name = "用户管理")
public class UserCommands {

    private final UserService userService;

    public UserCommands(UserService userService) {
        this.userService = userService;
    }

    /**
     * shell:>user list
     * 返回值会由 Shell 打印到终端，无需自己 System.out。
     */
    @Command(name = "list", description = "列出全部用户")
    public String list() {
        String rows = userService.list().stream()
                .map(u -> u.name() + "\t" + u.role())
                .collect(Collectors.joining("\n"));
        return "name\trole\n" + rows;
    }

    /**
     * shell:>user add --name=alice --role=ops
     * 约束注解在方法执行前由 Bean Validation 校验。
     */
    @Command(name = "add", description = "新增用户")
    public String add(
            @Option(longName = "name", required = true, description = "用户名")
            @NotBlank(message = "用户名不能为空")
            @Size(max = 32, message = "用户名最长 32 字符")
            String name,
            @Option(longName = "role", defaultValue = "viewer", description = "角色：admin/ops/viewer")
            String role) {
        User user = userService.add(name, role);
        return "已创建：" + user.name() + "（" + user.role() + "）";
    }

}
