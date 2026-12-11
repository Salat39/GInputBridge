package com.salat.gbinder.adb;

import java.lang.reflect.Method;

public final class DimActivityHelper {
    private DimActivityHelper() { }

    public static void main(String[] args) {
        try {
            Class<?> api = Class.forName("android.app.IActivityTaskManager");
            Class<?> policy = Class.forName("android.app.IActivityStartPolicy");
            Class<?> binderType = Class.forName("android.os.IBinder");
            Object binder = Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String.class).invoke(null, "activity_task");
            if (binder == null) throw new IllegalStateException("activity_task is not ready");
            Object manager = Class.forName("android.app.IActivityTaskManager$Stub")
                    .getMethod("asInterface", binderType).invoke(null, binder);
            if (manager == null) throw new IllegalStateException("ActivityTaskManager is not ready");
            Method clear = api.getMethod("unregisterActivityStartPolicy", policy);
            clear.invoke(manager, new Object[] { null });
        } catch (Exception e) {
            System.exit(1);
        }
    }
}
