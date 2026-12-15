import model.Money;
import model.Wallet;

public class MoneyTest {
    public static void main(String[] args) {
        for (long paise : new long[]{0, 1, -1, 105, -199, Long.MAX_VALUE, Long.MIN_VALUE}) {
            String formatted = Money.format(paise);
            if (!formatted.matches("Rs[.] -?[0-9]+[.][0-9]{2}") || Money.parse(formatted.substring(4)) != paise) {
                throw new AssertionError("Incorrect money conversion for " + paise);
            }
        }
        for (String amount : new String[]{null, "", "abc", "0.001", "92233720368547758.08", "1e100000000"}) {
            try {
                Money.parse(amount);
                throw new AssertionError("Invalid amount accepted: " + amount);
            } catch (IllegalArgumentException expected) {
                // No rounding or silent overflow.
            }
        }
        Wallet wallet = new Wallet("WAL-101", "OWN-1");
        wallet.credit(Long.MAX_VALUE);
        try {
            wallet.credit(1);
            throw new AssertionError("Balance overflow accepted");
        } catch (ArithmeticException expected) {
            if (wallet.getBalance() != Long.MAX_VALUE) {
                throw new AssertionError("Overflow changed the balance");
            }
        }
        System.out.println("Money conversion and wallet overflow checks passed.");
    }
}
