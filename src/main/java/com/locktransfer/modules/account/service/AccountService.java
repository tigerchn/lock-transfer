package com.locktransfer.modules.account.service;

import com.locktransfer.common.api.PageResult;
import com.locktransfer.modules.account.dto.CreateAccountCommand;
import com.locktransfer.modules.account.dto.FundChangeCommand;
import com.locktransfer.modules.account.dto.TransferCommand;
import com.locktransfer.modules.account.vo.AccountFlowVO;
import com.locktransfer.modules.account.vo.AccountVO;
import com.locktransfer.modules.account.vo.FundChangeVO;
import com.locktransfer.modules.account.vo.TransferVO;

public interface AccountService {

    TransferVO transfer(TransferCommand command);

    FundChangeVO recharge(FundChangeCommand command);

    FundChangeVO withdraw(FundChangeCommand command);

    AccountVO getAccount(Long userId);

    AccountVO createAccount(CreateAccountCommand command);

    PageResult<AccountFlowVO> pageFlows(Long userId, String requestNo, long current, long size);
}
