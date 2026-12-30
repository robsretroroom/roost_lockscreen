package app.hearth.roost.other;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/** Somebody else's accessibility service, for tools/lockout-test.sh: whatever Roost does, it stays on. In Java, because it runs without Roost's libraries. */
public class OtherService extends AccessibilityService {
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
}
