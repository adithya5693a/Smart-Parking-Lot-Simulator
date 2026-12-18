package parking.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

// [U1 | Stack] [U5 | Generic class]
final class EventBuffer<T> {
    private final Stack<T> events = new Stack<>();

    void add(T event) {
        if (events.size() == 100) events.remove(0);
        events.push(event);
    }

    List<T> newestFirst() {
        Stack<T> copy = new Stack<>();
        copy.addAll(events);
        List<T> result = new ArrayList<>(copy.size());
        while (!copy.empty()) result.add(copy.pop());
        return List.copyOf(result);
    }
}
