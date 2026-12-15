import model.Role;

public class RoleTest {
    public static void main(String[] args) {
        for (Role role : Role.values()) {
            boolean admin = role == Role.ADMIN;
            for (int i = 1; i <= 9; i++) {
                String choice = String.valueOf(i);
                check(role.canOpen(choice), admin ? "1234568" : "124", choice);
                check(role.canUseRegistration(choice), admin ? "12345" : "125", choice);
                check(role.canUseWallet(choice), admin ? "123456789" : "12478", choice);
                check(role.canUseToll(i), admin ? "1245" : "123", choice);
            }
        }
        System.out.println("Role checks passed.");
    }

    private static void check(boolean allowed, String options, String choice) {
        if (allowed != options.contains(choice)) {
            throw new AssertionError("Unexpected access for " + choice + " in " + options);
        }
    }
}
