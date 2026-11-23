
package thread;

import model.TollReceipt;
import model.TollRequest;
import service.PaymentProcessor;

public class TollSimulation {

    private final PaymentProcessor processor;

    public TollSimulation(PaymentProcessor processor) {
        this.processor = processor;
    }

    // Multiple different toll passages run concurrently
    public void runDistinctPassages(TollRequest[] requests)
            throws InterruptedException {

        Thread[] threads = new Thread[requests.length];
        TollTask[] tasks = new TollTask[requests.length];

        for (int i = 0; i < requests.length; i++) {

            tasks[i] = new TollTask(processor, requests[i]);

            threads[i] = new Thread(tasks[i]);
            threads[i].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        System.out.println("\n===== DISTINCT PASSAGE RESULTS =====");

        for (int i = 0; i < tasks.length; i++) {

            if (tasks[i].getFailure() != null) {
                System.out.println("Task " + (i + 1) + " failed: "
                        + tasks[i].getFailure().getMessage());
            } else {
                System.out.println("Task " + (i + 1) + ": "
                        + tasks[i].getReceipt());
            }
        }
    }

    // Same passage request submitted by multiple threads
    public void runDuplicatePassage(TollRequest request, int threadCount)
            throws InterruptedException {

        Thread[] threads = new Thread[threadCount];
        TollTask[] tasks = new TollTask[threadCount];

        for (int i = 0; i < threadCount; i++) {

            tasks[i] = new TollTask(processor, request);

            threads[i] = new Thread(tasks[i]);
            threads[i].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        System.out.println("\n===== DUPLICATE PASSAGE RESULTS =====");

        for (int i = 0; i < tasks.length; i++) {

            TollReceipt receipt = tasks[i].getReceipt();

            if (tasks[i].getFailure() != null) {
                System.out.println("Task " + (i + 1) + " failed: "
                        + tasks[i].getFailure().getMessage());
            } else {
                System.out.println("Task " + (i + 1) + ": "
                        + receipt);

                if (receipt.isReplay()) {
                    System.out.println("Duplicate detected: No new debit.");
                }
            }
        }
    }
}
