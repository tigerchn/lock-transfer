package com.locktransfer.modules.account.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.locktransfer.common.api.ResultCode;
import com.locktransfer.common.exception.BizException;
import com.locktransfer.common.util.IdGenerator;
import com.locktransfer.common.util.MoneyUtils;
import com.locktransfer.modules.account.dto.TransferCommand;
import com.locktransfer.modules.account.entity.AccountFlow;
import com.locktransfer.modules.account.entity.UserAccount;
import com.locktransfer.modules.account.enums.OpType;
import com.locktransfer.modules.account.mapper.AccountFlowMapper;
import com.locktransfer.modules.account.mapper.UserAccountMapper;
import com.locktransfer.modules.account.service.AccountTransferTxService;
import com.locktransfer.modules.account.vo.TransferVO;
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
public class AccountTransferTxServiceImpl implements AccountTransferTxService {

    private final UserAccountMapper userAccountMapper;
    private final AccountFlowMapper accountFlowMapper;
    private final IdGenerator idGenerator;

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 5)
    public TransferVO execute(TransferCommand command) {
        TransferVO existed = findByRequestNo(command.getRequestNo());
        if (existed != null) {
            assertSamePayload(command, existed);
            existed.setIdempotentHit(true);
            return existed;
        }

        BigDecimal amount = MoneyUtils.normalize(command.getAmount());
        UserAccount from = requireAccount(command.getFromUserId());
        UserAccount to = requireAccount(command.getToUserId());
        if (from.getBalance().compareTo(amount) < 0) {
            throw new BizException(ResultCode.INSUFFICIENT_BALANCE);
        }

        BigDecimal fromBefore = MoneyUtils.normalize(from.getBalance());
        BigDecimal fromAfter = MoneyUtils.subtract(fromBefore, amount);
        BigDecimal toBefore = MoneyUtils.normalize(to.getBalance());
        BigDecimal toAfter = MoneyUtils.add(toBefore, amount);

        String outFlowNo = idGenerator.nextId();
        String inFlowNo = idGenerator.nextId();
        applyBalanceChanges(from, to, amount);

        AccountFlow outFlow = buildFlow(command, outFlowNo, from.getId(), to.getId(),
                OpType.TRANSFER_OUT, amount, fromBefore, fromAfter);
        AccountFlow inFlow = buildFlow(command, inFlowNo, to.getId(), from.getId(),
                OpType.TRANSFER_IN, amount, toBefore, toAfter);
        insertFlowsInUserOrder(outFlow, inFlow);

        log.info("transfer success, requestNo={}, from={}, to={}, amount={}",
                command.getRequestNo(), from.getId(), to.getId(), amount);
        return buildResult(command.getRequestNo(), from.getId(), to.getId(), amount,
                fromAfter, toAfter, outFlowNo, inFlowNo, LocalDateTime.now(), false);
    }

    @Override
    @Transactional(readOnly = true)
    public TransferVO findByRequestNo(String requestNo) {
        List<AccountFlow> flows = listByRequestNo(requestNo);
        if (flows.isEmpty()) {
            return null;
        }
        AccountFlow out = findOp(flows, OpType.TRANSFER_OUT);
        AccountFlow in = findOp(flows, OpType.TRANSFER_IN);
        if (out == null || in == null || flows.size() != 2) {
            throw new BizException(ResultCode.IDEMPOTENT_PAYLOAD_MISMATCH);
        }
        return buildResult(requestNo, out.getUserId(), in.getUserId(), out.getAmount(),
                out.getBalanceAfter(), in.getBalanceAfter(),
                out.getFlowNo(), in.getFlowNo(), out.getCreatedAt(), false);
    }

    private List<AccountFlow> listByRequestNo(String requestNo) {
        return accountFlowMapper.selectList(new LambdaQueryWrapper<AccountFlow>()
                .eq(AccountFlow::getRequestNo, requestNo));
    }

    private AccountFlow findOp(List<AccountFlow> flows, OpType opType) {
        return flows.stream()
                .filter(item -> opType.name().equals(item.getOpType()))
                .findFirst()
                .orElse(null);
    }

    private void applyBalanceChanges(UserAccount from, UserAccount to, BigDecimal amount) {
        if (from.getId() < to.getId()) {
            deduct(from, amount);
            credit(to, amount);
        } else {
            credit(to, amount);
            deduct(from, amount);
        }
    }

    private void insertFlowsInUserOrder(AccountFlow outFlow, AccountFlow inFlow) {
        if (outFlow.getUserId() < inFlow.getUserId()) {
            accountFlowMapper.insert(outFlow);
            accountFlowMapper.insert(inFlow);
        } else {
            accountFlowMapper.insert(inFlow);
            accountFlowMapper.insert(outFlow);
        }
    }

    private void deduct(UserAccount account, BigDecimal amount) {
        int deducted = userAccountMapper.deductBalance(account.getId(), amount);
        if (deducted == 1) {
            return;
        }
        UserAccount latest = userAccountMapper.selectById(account.getId());
        if (latest == null) {
            throw new BizException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        if (latest.getBalance().compareTo(amount) < 0) {
            throw new BizException(ResultCode.INSUFFICIENT_BALANCE);
        }
        throw new BizException(ResultCode.BALANCE_CONFLICT);
    }

    private void credit(UserAccount account, BigDecimal amount) {
        int credited = userAccountMapper.creditBalance(account.getId(), amount);
        if (credited != 1) {
            throw new BizException(ResultCode.BALANCE_CONFLICT);
        }
    }

    private UserAccount requireAccount(Long userId) {
        UserAccount account = userAccountMapper.selectById(userId);
        if (account == null) {
            throw new BizException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        return account;
    }

    private AccountFlow buildFlow(TransferCommand command, String flowNo, Long userId, Long oppositeUserId,
                                  OpType opType, BigDecimal amount, BigDecimal before, BigDecimal after) {
        AccountFlow flow = new AccountFlow();
        flow.setFlowNo(flowNo);
        flow.setRequestNo(command.getRequestNo());
        flow.setUserId(userId);
        flow.setOppositeUserId(oppositeUserId);
        flow.setOpType(opType.name());
        flow.setAmount(amount);
        flow.setBalanceBefore(before);
        flow.setBalanceAfter(after);
        flow.setRemark(command.getRemark());
        return flow;
    }

    private TransferVO buildResult(String requestNo, Long fromUserId, Long toUserId, BigDecimal amount,
                                   BigDecimal fromAfter, BigDecimal toAfter,
                                   String outFlowNo, String inFlowNo, LocalDateTime transferredAt,
                                   boolean idempotentHit) {
        return TransferVO.builder()
                .idempotentHit(idempotentHit)
                .requestNo(requestNo)
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .amount(amount)
                .fromBalanceAfter(fromAfter)
                .toBalanceAfter(toAfter)
                .outFlowNo(outFlowNo)
                .inFlowNo(inFlowNo)
                .transferredAt(transferredAt)
                .build();
    }

    static void assertSamePayload(TransferCommand command, TransferVO existed) {
        BigDecimal amount = MoneyUtils.normalize(command.getAmount());
        if (!existed.getFromUserId().equals(command.getFromUserId())
                || !existed.getToUserId().equals(command.getToUserId())
                || existed.getAmount().compareTo(amount) != 0) {
            throw new BizException(ResultCode.IDEMPOTENT_PAYLOAD_MISMATCH);
        }
    }
}
