
package thread;

import model.TollReceipt;
import model.TollRequest;
import service.PaymentProcessor;

public class TollTask implements Runnable {

    private final PaymentProcessor processor;
    private final TollRequest request;

    private TollReceipt receipt;
    private RuntimeException failure;

    public TollTask(PaymentProcessor processor, TollRequest request) {
        this.processor = processor;
        this.request = request;
    }

    @Override
    public void run() {
        try {
            receipt = processor.process(request);
        } catch (RuntimeException e) {
            failure = e;
        }
    }

    public TollReceipt getReceipt() {
        return receipt;
    }

    public RuntimeException getFailure() {
        return failure;
    }
}
