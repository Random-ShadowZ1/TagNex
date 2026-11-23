
package model;

public class TagInactiveException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public TagInactiveException(String message) {
        super(message);
    }
}
