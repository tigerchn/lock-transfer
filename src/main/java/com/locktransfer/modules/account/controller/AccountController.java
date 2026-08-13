package com.locktransfer.modules.account.controller;

import com.locktransfer.common.api.PageResult;
import com.locktransfer.common.api.R;
import com.locktransfer.modules.account.dto.CreateAccountCommand;
import com.locktransfer.modules.account.dto.FundChangeCommand;
import com.locktransfer.modules.account.dto.TransferCommand;
import com.locktransfer.modules.account.service.AccountService;
import com.locktransfer.modules.account.vo.AccountFlowVO;
import com.locktransfer.modules.account.vo.AccountVO;
import com.locktransfer.modules.account.vo.FundChangeVO;
import com.locktransfer.modules.account.vo.TransferVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "账户资金")
public class AccountController {

    private final AccountService accountService;

    @PostMapping("/transfers")
    @Operation(summary = "用户转账", description = "同一 requestNo 幂等；按双方用户加锁，事务内条件更新余额并写入双边流水")
    public R<TransferVO> transfer(@Valid @RequestBody TransferCommand command) {
        return R.ok(accountService.transfer(command));
    }

    @PostMapping("/recharges")
    @Operation(summary = "用户充值", description = "同一 requestNo 幂等；按用户加锁后入账并写流水")
    public R<FundChangeVO> recharge(@Valid @RequestBody FundChangeCommand command) {
        return R.ok(accountService.recharge(command));
    }

    @PostMapping("/withdrawals")
    @Operation(summary = "用户提现", description = "同一 requestNo 幂等；按用户加锁后扣款并写流水，余额不足拒绝")
    public R<FundChangeVO> withdraw(@Valid @RequestBody FundChangeCommand command) {
        return R.ok(accountService.withdraw(command));
    }

    @PostMapping("/accounts")
    @Operation(summary = "开户")
    public R<AccountVO> create(@Valid @RequestBody CreateAccountCommand command) {
        return R.ok(accountService.createAccount(command));
    }

    @GetMapping("/accounts/{userId}")
    @Operation(summary = "查询账户余额")
    public R<AccountVO> get(@Parameter(description = "用户ID") @PathVariable @NotNull Long userId) {
        return R.ok(accountService.getAccount(userId));
    }

    @GetMapping("/accounts/{userId}/flows")
    @Operation(summary = "查询用户流水明细")
    public R<PageResult<AccountFlowVO>> flows(
            @PathVariable @NotNull Long userId,
            @RequestParam(required = false) String requestNo,
            @RequestParam(defaultValue = "1") @Min(1) long current,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) long size) {
        return R.ok(accountService.pageFlows(userId, requestNo, current, size));
    }
}
