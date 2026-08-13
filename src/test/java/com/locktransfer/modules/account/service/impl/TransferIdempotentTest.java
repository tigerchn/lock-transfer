package com.locktransfer.modules.account.service.impl;

import com.locktransfer.common.exception.BizException;
import com.locktransfer.modules.account.dto.TransferCommand;
import com.locktransfer.modules.account.vo.TransferVO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransferIdempotentTest {

    @Test
    void samePayloadIsAccepted() {
        TransferCommand command = command(1001L, 1002L, "10.00");
        TransferVO existed = TransferVO.builder()
                .fromUserId(1001L)
                .toUserId(1002L)
                .amount(new BigDecimal("10.00"))
                .build();
        assertDoesNotThrow(() -> AccountTransferTxServiceImpl.assertSamePayload(command, existed));
    }

    @Test
    void differentAmountIsRejected() {
        TransferCommand command = command(1001L, 1002L, "10.00");
        TransferVO existed = TransferVO.builder()
                .fromUserId(1001L)
                .toUserId(1002L)
                .amount(new BigDecimal("20.00"))
                .build();
        assertThrows(BizException.class, () -> AccountTransferTxServiceImpl.assertSamePayload(command, existed));
    }

    private TransferCommand command(Long from, Long to, String amount) {
        TransferCommand command = new TransferCommand();
        command.setRequestNo("T202608130001");
        command.setFromUserId(from);
        command.setToUserId(to);
        command.setAmount(new BigDecimal(amount));
        return command;
    }
}
