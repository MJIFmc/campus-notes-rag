/**
 * 文件作用：为 MyBatis-Plus 装配分页拦截器，使 Mapper 层的 Page 查询自动生成带总数的分页 SQL
 * 所属层次：配置层（@Configuration/@ConfigurationProperties）
 * 代码逻辑：
 * 1. 类上标注 @Configuration，启动时把 mybatisPlusInterceptor() 注册为 MybatisPlusInterceptor 类型的 Bean，作用于全局 Mapper。
 * 2. 方法内新建 MybatisPlusInterceptor 并 addInnerInterceptor 加入 PaginationInnerInterceptor，设定数据库方言为 DbType.MYSQL。
 * 3. 插件在 SQL 执行前改写语句：按 Page 的页码与每页条数追加 LIMIT 子句，并额外执行 count 查询回填总记录数。
 * 4. 分页参数由业务层构造的 Page 对象传入，拦截器据此生效，因此 Service 层无需手写分页 SQL。
 */
package com.campus.notes.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
