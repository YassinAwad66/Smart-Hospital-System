package service;

import model.Identifiable;

import java.util.Collection;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IdGenerator {
    private static final AtomicInteger NEXT_IN_MEMORY_ID = new AtomicInteger(1);

    private IdGenerator() {
    }

    public static String next(String prefix, Collection<? extends Identifiable> items) {
        int highest = 0;
        Pattern pattern = Pattern.compile(Pattern.quote(prefix) + ".*?(\\d+)$");
        for (Identifiable item : items) {
            Matcher matcher = pattern.matcher(item.getId());
            if (matcher.matches()) {
                highest = Math.max(highest, Integer.parseInt(matcher.group(1)));
            }
        }
        return format(prefix, highest + 1);
    }

    public static String next(String prefix) {
        return format(prefix, NEXT_IN_MEMORY_ID.getAndIncrement());
    }

    private static String format(String prefix, int number) {
        return String.format(Locale.ROOT, "%s%03d", prefix, number);
    }
}
