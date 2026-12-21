package com.mendelspea.focus;

import android.app.NotificationManager;
import android.content.Context;

/** Only release quiet mode when we were the ones who requested it. */
final class Silence {
    static void sync(Context context, State s) {
        boolean wanted = s.active() && !s.resting() && s.p.getBoolean("quiet", false)
                && FocusService.enabled(context);
        boolean ours = s.p.getBoolean("quiet_owned", false);
        if (wanted == ours) return;
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null || !nm.isNotificationPolicyAccessGranted()) return;
        try {
            int current = nm.getCurrentInterruptionFilter();
            if (wanted && current != NotificationManager.INTERRUPTION_FILTER_ALL) return;
            if (wanted || android.os.Build.VERSION.SDK_INT >= 35 ||
                    current == NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
                nm.setInterruptionFilter(wanted ? NotificationManager.INTERRUPTION_FILTER_PRIORITY
                                                : NotificationManager.INTERRUPTION_FILTER_ALL);
            }
            s.p.edit().putBoolean("quiet_owned", wanted).apply();
        } catch (SecurityException ignored) {
            // The user can revoke policy access while a session is running.
        }
    }
}
