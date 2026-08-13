package com.locktransfer.modules.account.service;

import com.locktransfer.modules.account.dto.FundChangeCommand;
import com.locktransfer.modules.account.enums.OpType;
import com.locktransfer.modules.account.vo.FundChangeVO;

public interface AccountFundTxService {

    FundChangeVO execute(FundChangeCommand command, OpType opType);

    FundChangeVO findByRequestNo(String requestNo);
}
