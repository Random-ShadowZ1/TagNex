import java.util.Arrays;
import java.util.UUID;
import model.Role;
import model.User;
import util.PasswordUtil;

public class PasswordTest {
    public static void main(String[] args) {
        char[] password = UUID.randomUUID().toString().toCharArray();
        User first = PasswordUtil.createUser("first", Role.ADMIN, password);
        User second = PasswordUtil.createUser("second", Role.OPERATOR, password);
        if (Arrays.equals(first.getSalt(), second.getSalt())
                || Arrays.equals(first.getPasswordHash(), second.getPasswordHash())
                || !PasswordUtil.matches(password, first)
                || PasswordUtil.matches(new char[0], first)) {
            throw new AssertionError("Password check failed.");
        }
        System.out.println("Password checks passed.");
    }
}
