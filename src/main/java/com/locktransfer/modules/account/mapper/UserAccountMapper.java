package com.locktransfer.modules.account.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.locktransfer.modules.account.entity.UserAccount;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

public interface UserAccountMapper extends BaseMapper<UserAccount> {

    /**
     * 条件扣减：余额充足才成功。并发安全依赖外层分布式锁 + 本 SQL 条件。
     */
    @Update("""
            UPDATE user_account
               SET balance = balance - #{amount},
                   updated_at = NOW()
             WHERE id = #{id}
               AND balance >= #{amount}
            """)
    int deductBalance(@Param("id") Long id, @Param("amount") BigDecimal amount);

    @Update("""
            UPDATE user_account
               SET balance = balance + #{amount},
                   updated_at = NOW()
             WHERE id = #{id}
            """)
    int creditBalance(@Param("id") Long id, @Param("amount") BigDecimal amount);
}
