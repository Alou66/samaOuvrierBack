package sn.samaouvrier.util;

public final class PhoneUtils {

    private PhoneUtils() {
    }

    /** Retire espaces, points et tirets pour ne garder que les chiffres. */
    public static String normalize(String phone) {
        return phone == null ? null : phone.replaceAll("[\\s.-]", "");
    }
}
