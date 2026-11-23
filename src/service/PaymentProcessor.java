package service;

import model.TollReceipt;
import model.TollRequest;

public interface PaymentProcessor {
    TollReceipt process(TollRequest request);
}