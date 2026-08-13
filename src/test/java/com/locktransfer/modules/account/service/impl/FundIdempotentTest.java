package com.locktransfer.modules.account.service.impl;

import com.locktransfer.common.exception.BizException;
import com.locktransfer.modules.account.dto.FundChangeCommand;
import com.locktransfer.modules.account.enums.OpType;
import com.locktransfer.modules.account.vo.FundChangeVO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FundIdempotentTest {

    @Test
    void samePayloadIsAccepted() {
        FundChangeCommand command = command(1001L, "200.00");
        FundChangeVO existed = FundChangeVO.builder()
                .userId(1001L)
                .amount(new BigDecimal("200.00"))
                .opType(OpType.RECHARGE.name())
                .build();
        assertDoesNotThrow(() -> AccountFundTxServiceImpl.assertSamePayload(command, OpType.RECHARGE, existed));
    }

    @Test
    void differentOpTypeIsRejected() {
        FundChangeCommand command = command(1001L, "200.00");
        FundChangeVO existed = FundChangeVO.builder()
                .userId(1001L)
                .amount(new BigDecimal("200.00"))
                .opType(OpType.WITHDRAW.name())
                .build();
        assertThrows(BizException.class,
                () -> AccountFundTxServiceImpl.assertSamePayload(command, OpType.RECHARGE, existed));
    }

    private FundChangeCommand command(Long userId, String amount) {
        FundChangeCommand command = new FundChangeCommand();
        command.setRequestNo("R202608130001");
        command.setUserId(userId);
        command.setAmount(new BigDecimal(amount));
        return command;
    }
}
