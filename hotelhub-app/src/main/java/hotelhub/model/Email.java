
package hotelhub.model;

public final class Email {

    private final String value;

    public Email(String value) {
        if (value == null || !value.trim().matches(
                "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException("Invalid email address");
        }

        this.value = value.trim();
    }

    public String value() {
        return value;
    }
}
