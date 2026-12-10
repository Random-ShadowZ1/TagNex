package thread;

import model.Money;
import model.TollReceipt;
import model.TollRequest;
import model.TollTransaction;
import service.PaymentProcessor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class TollSimulation {

    private final PaymentProcessor processor;

    public TollSimulation(PaymentProcessor processor) {
        this.processor = processor;
    }

    /**
     * Multiple different toll passages run concurrently.
     * Every different passage ID can represent a separate payment.
     */
    public void runDistinctPassages(TollRequest[] requests) throws InterruptedException {
        System.out.println("\n===== DISTINCT PASSAGE RESULTS =====");

        if (requests == null || requests.length == 0) {
            System.out.println("No passage requests to process.");
            return;
        }

        ExecutorService executor = Executors.newFixedThreadPool(Math.min(4, requests.length));
        try {
            List<Future<TollReceipt>> results = new ArrayList<>();
            for (TollRequest request : requests) {
                Callable<TollReceipt> task = () -> processor.process(request);
                results.add(executor.submit(task));
            }

            for (int i = 0; i < results.size(); i++) {
                try {
                    printReceipt("Task " + (i + 1), results.get(i).get());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    String message = cause == null ? e.getMessage() : cause.getMessage();
                    System.out.println("Task " + (i + 1) + " failed: " + message);
                }
            }
        } finally {
            executor.shutdown();
        }
    }

    /**
     * Same passage request submitted by multiple threads.
     * The first successful request creates the actual transaction.
     * Later duplicate requests return the already-created transaction as a replay.
     * They must NOT create another debit.
     */
    public void runDuplicatePassage(TollRequest request, int threadCount) throws InterruptedException {
        System.out.println("\n===== DUPLICATE PASSAGE RESULTS =====");
        if (request == null) {
            throw new IllegalArgumentException("Passage request cannot be null.");
        }
        if (threadCount != 5) {
            throw new IllegalArgumentException("Duplicate passage simulation uses exactly 5 workers.");
        }

        ExecutorService executor = Executors.newFixedThreadPool(5);
        CountDownLatch ready = new CountDownLatch(5);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<TollReceipt>> results = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                Callable<TollReceipt> task = () -> {
                    ready.countDown();
                    start.await();
                    return processor.process(request);
                };
                results.add(executor.submit(task));
            }

            ready.await();
            start.countDown();
            for (int i = 0; i < results.size(); i++) {
                try {
                    printReceipt("Task " + (i + 1), results.get(i).get());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    String message = cause == null ? e.getMessage() : cause.getMessage();
                    System.out.println("Task " + (i + 1) + " failed: " + message);
                }
            }
        } finally {
            start.countDown();
            executor.shutdown();
        }
    }

    /**
     * Human-readable receipt.
     * Money is always displayed in Rs. even though internal value is stored in paise.
     */
    private void printReceipt(String taskName, TollReceipt receipt) {
        if (receipt == null) {
            System.out.println(taskName + ": No receipt returned.");
            return;
        }

        TollTransaction transaction = receipt.getTransaction();

        System.out.println("\n" + taskName + ":");
        System.out.println("  Transaction ID: " + transaction.getTransactionId());
        System.out.println("  Passage ID: " + transaction.getPassageId());
        System.out.println("  Tag ID: " + transaction.getTagId());
        System.out.println("  Plaza ID: " + transaction.getPlazaId());
        System.out.println("  Lane ID: " + transaction.getLaneId());
        System.out.println("  Amount: " + Money.format(transaction.getAmount()));
        System.out.println("  Balance after: " + Money.format(transaction.getBalanceAfter()));

        /*
         * IMPORTANT:
         * A replay is not another SUCCESS and it is not a new FAILED TollTransaction.
         * It is a duplicate request that was deliberately not processed.
         */
        if (receipt.isReplay()) {
            System.out.println("  Payment status: NOT PROCESSED (DUPLICATE)");
            System.out.println("  Message: Duplicate passage detected - no new debit");
        } else {
            System.out.println("  Payment status: " + transaction.getStatus());
            System.out.println("  Message: " + transaction.getMessage());
        }

        System.out.println("  Date/Time: " + transaction.getTimestamp());
    }
}
