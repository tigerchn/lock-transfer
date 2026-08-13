package com.locktransfer.modules.account.service;

import com.locktransfer.modules.account.dto.TransferCommand;
import com.locktransfer.modules.account.vo.TransferVO;

public interface AccountTransferTxService {

    TransferVO execute(TransferCommand command);

    TransferVO findByRequestNo(String requestNo);
}
