/**
 * 文件作用：以 @SpringBootTest 集成测试验证 UserMapper 对用户表的写入与按主键查询，并确认用户名唯一约束在数据库层面生效。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. @SpringBootTest 启动完整 Spring 上下文（含 MyBatis-Plus 与数据源），@Autowired 注入 UserMapper；类级 @Transactional 使每个测试方法结束后自动回滚，避免污染测试库。
 * 2. insertsAndFindsUser 构造 User（username、BCrypt 形式的 passwordHash、Role.STUDENT.name()）调用 insert，断言自增主键 userId 已回填，再用 selectById 查回并比对 username。
 * 3. rejectsDuplicateUsername 先插入 bob_test 再插入同名用户，断言数据库唯一索引触发 DuplicateKeyException。
 */
package com.campus.notes.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class UserMapperTest {

    @Autowired
    UserMapper userMapper;

    @Test
    void insertsAndFindsUser() {
        User user = new User();
        user.setUsername("alice_test");
        user.setPasswordHash("$2a$10$abcdefghijklmnopqrstuv");
        user.setRole(Role.STUDENT.name());

        userMapper.insert(user);

        assertThat(user.getUserId()).isNotNull();
        assertThat(userMapper.selectById(user.getUserId()).getUsername())
                .isEqualTo("alice_test");
    }

    @Test
    void rejectsDuplicateUsername() {
        User first = new User();
        first.setUsername("bob_test");
        first.setPasswordHash("$2a$10$abcdefghijklmnopqrstuv");
        first.setRole(Role.STUDENT.name());
        userMapper.insert(first);

        User second = new User();
        second.setUsername("bob_test");
        second.setPasswordHash("$2a$10$abcdefghijklmnopqrstuv");
        second.setRole(Role.STUDENT.name());

        assertThatThrownBy(() -> userMapper.insert(second))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
