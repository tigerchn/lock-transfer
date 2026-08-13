package com.locktransfer.modules.account.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.locktransfer.common.api.ResultCode;
import com.locktransfer.common.exception.BizException;
import com.locktransfer.common.util.IdGenerator;
import com.locktransfer.common.util.MoneyUtils;
import com.locktransfer.modules.account.dto.FundChangeCommand;
import com.locktransfer.modules.account.entity.AccountFlow;
import com.locktransfer.modules.account.entity.UserAccount;
import com.locktransfer.modules.account.enums.OpType;
import com.locktransfer.modules.account.mapper.AccountFlowMapper;
import com.locktransfer.modules.account.mapper.UserAccountMapper;
import com.locktransfer.modules.account.service.AccountFundTxService;
import com.locktransfer.modules.account.vo.FundChangeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountFundTxServiceImpl implements AccountFundTxService {

    private final UserAccountMapper userAccountMapper;
    private final AccountFlowMapper accountFlowMapper;
    private final IdGenerator idGenerator;

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 5)
    public FundChangeVO execute(FundChangeCommand command, OpType opType) {
        FundChangeVO existed = findByRequestNo(command.getRequestNo());
        if (existed != null) {
            assertSamePayload(command, opType, existed);
            existed.setIdempotentHit(true);
            return existed;
        }

        BigDecimal amount = MoneyUtils.normalize(command.getAmount());
        UserAccount account = requireAccount(command.getUserId());
        BigDecimal before = MoneyUtils.normalize(account.getBalance());
        BigDecimal after = opType == OpType.WITHDRAW
                ? MoneyUtils.subtract(before, amount)
                : MoneyUtils.add(before, amount);
        if (opType == OpType.WITHDRAW && before.compareTo(amount) < 0) {
            throw new BizException(ResultCode.INSUFFICIENT_BALANCE);
        }

        String flowNo = idGenerator.nextId();
        applyBalance(account.getId(), amount, opType);
        accountFlowMapper.insert(buildFlow(command, flowNo, opType, amount, before, after));

        log.info("fund {} success, requestNo={}, userId={}, amount={}",
                opType, command.getRequestNo(), command.getUserId(), amount);
        return buildResult(command.getRequestNo(), opType.name(), command.getUserId(),
                amount, before, after, flowNo, LocalDateTime.now(), false);
    }

    @Override
    @Transactional(readOnly = true)
    public FundChangeVO findByRequestNo(String requestNo) {
        List<AccountFlow> flows = accountFlowMapper.selectList(new LambdaQueryWrapper<AccountFlow>()
                .eq(AccountFlow::getRequestNo, requestNo));
        if (flows.isEmpty()) {
            return null;
        }
        if (flows.size() != 1) {
            throw new BizException(ResultCode.IDEMPOTENT_PAYLOAD_MISMATCH);
        }
        AccountFlow flow = flows.get(0);
        if (!OpType.RECHARGE.name().equals(flow.getOpType())
                && !OpType.WITHDRAW.name().equals(flow.getOpType())) {
            throw new BizException(ResultCode.IDEMPOTENT_PAYLOAD_MISMATCH);
        }
        return buildResult(flow.getRequestNo(), flow.getOpType(), flow.getUserId(),
                flow.getAmount(), flow.getBalanceBefore(), flow.getBalanceAfter(),
                flow.getFlowNo(), flow.getCreatedAt(), false);
    }

    private void applyBalance(Long userId, BigDecimal amount, OpType opType) {
        int affected = opType == OpType.WITHDRAW
                ? userAccountMapper.deductBalance(userId, amount)
                : userAccountMapper.creditBalance(userId, amount);
        if (affected == 1) {
            return;
        }
        UserAccount latest = userAccountMapper.selectById(userId);
        if (latest == null) {
            throw new BizException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        if (opType == OpType.WITHDRAW && latest.getBalance().compareTo(amount) < 0) {
            throw new BizException(ResultCode.INSUFFICIENT_BALANCE);
        }
        throw new BizException(ResultCode.BALANCE_CONFLICT);
    }

    private UserAccount requireAccount(Long userId) {
        UserAccount account = userAccountMapper.selectById(userId);
        if (account == null) {
            throw new BizException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        return account;
    }

    private AccountFlow buildFlow(FundChangeCommand command, String flowNo, OpType opType,
                                  BigDecimal amount, BigDecimal before, BigDecimal after) {
        AccountFlow flow = new AccountFlow();
        flow.setFlowNo(flowNo);
        flow.setRequestNo(command.getRequestNo());
        flow.setUserId(command.getUserId());
        flow.setOppositeUserId(null);
        flow.setOpType(opType.name());
        flow.setAmount(amount);
        flow.setBalanceBefore(before);
        flow.setBalanceAfter(after);
        flow.setRemark(command.getRemark());
        return flow;
    }

    private FundChangeVO buildResult(String requestNo, String opType, Long userId, BigDecimal amount,
                                     BigDecimal before, BigDecimal after, String flowNo,
                                     LocalDateTime finishedAt, boolean idempotentHit) {
        return FundChangeVO.builder()
                .idempotentHit(idempotentHit)
                .opType(opType)
                .requestNo(requestNo)
                .userId(userId)
                .amount(amount)
                .balanceBefore(before)
                .balanceAfter(after)
                .flowNo(flowNo)
                .finishedAt(finishedAt)
                .build();
    }

    static void assertSamePayload(FundChangeCommand command, OpType opType, FundChangeVO existed) {
        BigDecimal amount = MoneyUtils.normalize(command.getAmount());
        if (!existed.getUserId().equals(command.getUserId())
                || existed.getAmount().compareTo(amount) != 0
                || !opType.name().equals(existed.getOpType())) {
            throw new BizException(ResultCode.IDEMPOTENT_PAYLOAD_MISMATCH);
        }
    }
}
