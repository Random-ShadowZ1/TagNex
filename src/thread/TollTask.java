package thread;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import model.TollReceipt;
import model.TollRequest;
import service.PaymentProcessor;

/**
 * Concurrent payment task returning a TollReceipt for an ExecutorService pool.
 */
public class TollTask implements Callable<TollReceipt> {

    private final PaymentProcessor processor;
    private final TollRequest request;
    private final CountDownLatch ready;
    private final CountDownLatch start;

    public TollTask(PaymentProcessor processor, TollRequest request) {
        this(processor, request, null, null);
    }

    public TollTask(
            PaymentProcessor processor,
            TollRequest request,
            CountDownLatch ready,
            CountDownLatch start) {
        this.processor = processor;
        this.request = request;
        this.ready = ready;
        this.start = start;
    }

    @Override
    public TollReceipt call() throws Exception {
        if (ready != null && start != null) {
            ready.countDown();
            start.await();
        }
        return processor.process(request);
    }
}
