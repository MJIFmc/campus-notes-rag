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
