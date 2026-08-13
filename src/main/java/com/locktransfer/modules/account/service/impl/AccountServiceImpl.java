package com.locktransfer.modules.account.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.locktransfer.common.api.PageResult;
import com.locktransfer.common.api.ResultCode;
import com.locktransfer.common.exception.BizException;
import com.locktransfer.common.util.MoneyUtils;
import com.locktransfer.lock.annotation.DistributedLock;
import com.locktransfer.lock.enums.LockScene;
import com.locktransfer.modules.account.config.TransferProperties;
import com.locktransfer.modules.account.dto.CreateAccountCommand;
import com.locktransfer.modules.account.dto.FundChangeCommand;
import com.locktransfer.modules.account.dto.TransferCommand;
import com.locktransfer.modules.account.entity.AccountFlow;
import com.locktransfer.modules.account.entity.UserAccount;
import com.locktransfer.modules.account.enums.OpType;
import com.locktransfer.modules.account.mapper.AccountFlowMapper;
import com.locktransfer.modules.account.mapper.UserAccountMapper;
import com.locktransfer.modules.account.service.AccountFundTxService;
import com.locktransfer.modules.account.service.AccountService;
import com.locktransfer.modules.account.service.AccountTransferTxService;
import com.locktransfer.modules.account.vo.AccountFlowVO;
import com.locktransfer.modules.account.vo.AccountVO;
import com.locktransfer.modules.account.vo.FundChangeVO;
import com.locktransfer.modules.account.vo.TransferVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountTransferTxService accountTransferTxService;
    private final AccountFundTxService accountFundTxService;
    private final UserAccountMapper userAccountMapper;
    private final AccountFlowMapper accountFlowMapper;
    private final TransferProperties transferProperties;

    /**
     * 同时锁请求号与双方用户：同一 requestNo 串行，余额变更按用户互斥。
     * 切面按字典序加锁；锁在独立 Bean 的事务方法之外，保证提交后再释放。
     */
    @Override
    @DistributedLock(
            scene = LockScene.ACCOUNT_TRANSFER,
            keys = {"#command.requestNo", "#command.fromUserId", "#command.toUserId"}
    )
    public TransferVO transfer(TransferCommand command) {
        validateTransfer(command);
        try {
            return accountTransferTxService.execute(command);
        } catch (DataIntegrityViolationException ex) {
            TransferVO existed = accountTransferTxService.findByRequestNo(command.getRequestNo());
            if (existed != null) {
                AccountTransferTxServiceImpl.assertSamePayload(command, existed);
                existed.setIdempotentHit(true);
                return existed;
            }
            throw new BizException(ResultCode.IDEMPOTENT_CONFLICT);
        }
    }

    @Override
    @DistributedLock(scene = LockScene.ACCOUNT_RECHARGE, keys = "#command.userId")
    public FundChangeVO recharge(FundChangeCommand command) {
        validateFund(command, transferProperties.getMaxRechargeAmount(), "超过单笔充值限额");
        return executeFund(command, OpType.RECHARGE);
    }

    @Override
    @DistributedLock(scene = LockScene.ACCOUNT_WITHDRAW, keys = "#command.userId")
    public FundChangeVO withdraw(FundChangeCommand command) {
        validateFund(command, transferProperties.getMaxWithdrawAmount(), "超过单笔提现限额");
        return executeFund(command, OpType.WITHDRAW);
    }

    private FundChangeVO executeFund(FundChangeCommand command, OpType opType) {
        try {
            return accountFundTxService.execute(command, opType);
        } catch (DataIntegrityViolationException ex) {
            FundChangeVO existed = accountFundTxService.findByRequestNo(command.getRequestNo());
            if (existed != null) {
                AccountFundTxServiceImpl.assertSamePayload(command, opType, existed);
                existed.setIdempotentHit(true);
                return existed;
            }
            throw new BizException(ResultCode.IDEMPOTENT_CONFLICT);
        }
    }

    @Override
    public AccountVO getAccount(Long userId) {
        return toAccountVO(requireAccount(userId));
    }

    @Override
    @DistributedLock(scene = LockScene.CUSTOM, sceneCode = "account:create", keys = "#command.userNo")
    public AccountVO createAccount(CreateAccountCommand command) {
        Long exists = userAccountMapper.selectCount(new LambdaQueryWrapper<UserAccount>()
                .eq(UserAccount::getUserNo, command.getUserNo()));
        if (exists != null && exists > 0) {
            throw new BizException(ResultCode.BAD_REQUEST, "用户编号已存在");
        }
        UserAccount account = new UserAccount();
        account.setUserNo(command.getUserNo());
        account.setUsername(command.getUsername());
        account.setBalance(MoneyUtils.normalize(command.getBalance()));
        try {
            userAccountMapper.insert(account);
        } catch (DataIntegrityViolationException ex) {
            throw new BizException(ResultCode.BAD_REQUEST, "用户编号已存在");
        }
        return toAccountVO(account);
    }

    @Override
    public PageResult<AccountFlowVO> pageFlows(Long userId, String requestNo, long current, long size) {
        requireAccount(userId);
        IPage<AccountFlow> page = accountFlowMapper.selectPage(
                new Page<>(current, Math.min(size, 200)),
                new LambdaQueryWrapper<AccountFlow>()
                        .eq(AccountFlow::getUserId, userId)
                        .eq(StringUtils.hasText(requestNo), AccountFlow::getRequestNo, requestNo)
                        .orderByDesc(AccountFlow::getId));
        List<AccountFlowVO> records = page.getRecords().stream().map(this::toFlowVO).toList();
        return PageResult.of(page, records);
    }

    private UserAccount requireAccount(Long userId) {
        UserAccount account = userAccountMapper.selectById(userId);
        if (account == null) {
            throw new BizException(ResultCode.ACCOUNT_NOT_FOUND);
        }
        return account;
    }

    private void validateTransfer(TransferCommand command) {
        if (command.getFromUserId().equals(command.getToUserId())) {
            throw new BizException(ResultCode.ACCOUNT_SAME);
        }
        if (!MoneyUtils.isPositive(command.getAmount()) || command.getAmount().scale() > MoneyUtils.SCALE) {
            throw new BizException(ResultCode.AMOUNT_INVALID);
        }
        BigDecimal amount = MoneyUtils.normalize(command.getAmount());
        if (amount.compareTo(transferProperties.getMaxAmount()) > 0) {
            throw new BizException(ResultCode.AMOUNT_INVALID, "超过单笔转账限额");
        }
        command.setAmount(amount);
    }

    private void validateFund(FundChangeCommand command, BigDecimal maxAmount, String overLimitMessage) {
        if (!MoneyUtils.isPositive(command.getAmount()) || command.getAmount().scale() > MoneyUtils.SCALE) {
            throw new BizException(ResultCode.AMOUNT_INVALID);
        }
        BigDecimal amount = MoneyUtils.normalize(command.getAmount());
        if (amount.compareTo(maxAmount) > 0) {
            throw new BizException(ResultCode.AMOUNT_INVALID, overLimitMessage);
        }
        command.setAmount(amount);
    }

    private AccountVO toAccountVO(UserAccount account) {
        return AccountVO.builder()
                .userId(account.getId())
                .userNo(account.getUserNo())
                .username(account.getUsername())
                .balance(account.getBalance())
                .updatedAt(account.getUpdatedAt())
                .build();
    }

    private AccountFlowVO toFlowVO(AccountFlow flow) {
        return AccountFlowVO.builder()
                .flowNo(flow.getFlowNo())
                .requestNo(flow.getRequestNo())
                .userId(flow.getUserId())
                .oppositeUserId(flow.getOppositeUserId())
                .opType(flow.getOpType())
                .amount(flow.getAmount())
                .balanceBefore(flow.getBalanceBefore())
                .balanceAfter(flow.getBalanceAfter())
                .remark(flow.getRemark())
                .createdAt(flow.getCreatedAt())
                .build();
    }
}
