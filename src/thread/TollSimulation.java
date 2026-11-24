package thread;

import model.Money;
import model.TollReceipt;
import model.TollRequest;
import model.TollTransaction;
import service.PaymentProcessor;

public class TollSimulation {

    private final PaymentProcessor processor;

    public TollSimulation(
            PaymentProcessor processor) {

        this.processor =
                processor;
    }

    /**
     * Multiple different toll passages
     * run concurrently.
     *
     * Every different passage ID can
     * represent a separate payment.
     */
    public void runDistinctPassages(
            TollRequest[] requests)
            throws InterruptedException {

        Thread[] threads =
                new Thread[requests.length];

        TollTask[] tasks =
                new TollTask[requests.length];

        for (int i = 0;
             i < requests.length;
             i++) {

            tasks[i] =
                    new TollTask(
                            processor,
                            requests[i]
                    );

            threads[i] =
                    new Thread(
                            tasks[i]
                    );

            threads[i].start();
        }

        for (Thread thread :
                threads) {

            thread.join();
        }

        System.out.println(
                "\n===== DISTINCT PASSAGE RESULTS ====="
        );

        for (int i = 0;
             i < tasks.length;
             i++) {

            if (tasks[i]
                    .getFailure()
                    != null) {

                System.out.println(
                        "Task "
                                + (i + 1)
                                + " failed: "
                                + tasks[i]
                                .getFailure()
                                .getMessage()
                );

            } else {

                printReceipt(
                        "Task "
                                + (i + 1),
                        tasks[i]
                                .getReceipt()
                );
            }
        }
    }

    /**
     * Same passage request submitted
     * by multiple threads.
     *
     * The first successful request
     * creates the actual transaction.
     *
     * Later duplicate requests return
     * the already-created transaction
     * as a replay.
     *
     * They must NOT create another debit.
     */
    public void runDuplicatePassage(
            TollRequest request,
            int threadCount)
            throws InterruptedException {

        Thread[] threads =
                new Thread[threadCount];

        TollTask[] tasks =
                new TollTask[threadCount];

        for (int i = 0;
             i < threadCount;
             i++) {

            tasks[i] =
                    new TollTask(
                            processor,
                            request
                    );

            threads[i] =
                    new Thread(
                            tasks[i]
                    );

            threads[i].start();
        }

        for (Thread thread :
                threads) {

            thread.join();
        }

        System.out.println(
                "\n===== DUPLICATE PASSAGE RESULTS ====="
        );

        for (int i = 0;
             i < tasks.length;
             i++) {

            if (tasks[i]
                    .getFailure()
                    != null) {

                System.out.println(
                        "Task "
                                + (i + 1)
                                + " failed: "
                                + tasks[i]
                                .getFailure()
                                .getMessage()
                );

            } else {

                printReceipt(
                        "Task "
                                + (i + 1),
                        tasks[i]
                                .getReceipt()
                );
            }
        }
    }

    /**
     * Human-readable receipt.
     *
     * Money is always displayed in Rs.
     * even though the internal value
     * is stored in paise.
     */
    private void printReceipt(
            String taskName,
            TollReceipt receipt) {

        if (receipt == null) {

            System.out.println(
                    taskName
                            + ": No receipt returned."
            );

            return;
        }

        TollTransaction transaction =
                receipt.getTransaction();

        System.out.println(
                "\n" + taskName + ":"
        );

        System.out.println(
                "  Transaction ID: "
                        + transaction
                        .getTransactionId()
        );

        System.out.println(
                "  Passage ID: "
                        + transaction
                        .getPassageId()
        );

        System.out.println(
                "  Tag ID: "
                        + transaction
                        .getTagId()
        );

        System.out.println(
                "  Plaza ID: "
                        + transaction
                        .getPlazaId()
        );

        System.out.println(
                "  Lane ID: "
                        + transaction
                        .getLaneId()
        );

        System.out.println(
                "  Amount: "
                        + Money.format(
                                transaction
                                        .getAmount()
                        )
        );

        System.out.println(
                "  Balance after: "
                        + Money.format(
                                transaction
                                        .getBalanceAfter()
                        )
        );

        /*
         * IMPORTANT:
         *
         * A replay is not another SUCCESS
         * and it is not a new FAILED
         * TollTransaction.
         *
         * It is a duplicate request that
         * was deliberately not processed.
         */
        if (receipt.isReplay()) {

            System.out.println(
                    "  Payment status: "
                            + "NOT PROCESSED (DUPLICATE)"
            );

            System.out.println(
                    "  Message: "
                            + "Duplicate passage detected - "
                            + "no new debit"
            );

        } else {

            System.out.println(
                    "  Payment status: "
                            + transaction
                            .getStatus()
            );

            System.out.println(
                    "  Message: "
                            + transaction
                            .getMessage()
            );
        }

        System.out.println(
                "  Date/Time: "
                        + transaction
                        .getTimestamp()
        );
    }
}