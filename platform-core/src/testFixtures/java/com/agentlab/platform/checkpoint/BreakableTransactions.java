package com.agentlab.platform.checkpoint;

import org.jooq.DSLContext;
import org.jooq.TransactionContext;
import org.jooq.TransactionProvider;
import org.jooq.impl.DSL;
import org.springframework.transaction.CannotCreateTransactionException;

public final class BreakableTransactions {

  private boolean broken;

  public void breakDown() {
    broken = true;
  }

  public void recover() {
    broken = false;
  }

  public DSLContext over(DSLContext database) {
    var working = database.configuration().transactionProvider();
    return DSL.using(
        database
            .configuration()
            .derive(
                new TransactionProvider() {
                  @Override
                  public void begin(TransactionContext context) {
                    if (broken) {
                      throw new CannotCreateTransactionException("Postgres is down");
                    }
                    working.begin(context);
                  }

                  @Override
                  public void commit(TransactionContext context) {
                    working.commit(context);
                  }

                  @Override
                  public void rollback(TransactionContext context) {
                    if (!broken) {
                      working.rollback(context);
                    }
                  }
                }));
  }
}
