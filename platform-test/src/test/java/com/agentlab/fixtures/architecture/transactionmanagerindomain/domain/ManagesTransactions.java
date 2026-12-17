package com.agentlab.fixtures.architecture.transactionmanagerindomain.domain;

import org.springframework.transaction.PlatformTransactionManager;

public record ManagesTransactions(PlatformTransactionManager transactionManager) {}
