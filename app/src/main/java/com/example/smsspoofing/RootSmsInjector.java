package com.example.smsspoofing;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/* loaded from: classes.dex */
public final class RootSmsInjector {
    private static final long TIMEOUT_MS = 15000;
    private static volatile String cachedSu;

    private RootSmsInjector() {
    }

    public static String q(String str) {
        if (str == null || str.length() == 0) {
            return "''";
        }
        return "'" + str.replace("'", "'\\''") + "'";
    }

    public static boolean inject(Context context, String str, String str2) {
        return injectWithCode(context, str, str2) == 0;
    }

    public static int injectWithCode(Context context, String sender, String body) {
        if (context == null) return -1;

        if (sender == null || sender.trim().length() == 0) {
            sender = "CUSTOM";
        }
        sender = sender.trim();
        if (body == null) {
            body = "";
        }

        String apkPath;
        try {
            apkPath = context.getApplicationInfo().sourceDir;
        } catch (Throwable t) {
            return -1;
        }
        if (apkPath == null || apkPath.length() == 0) {
            return -1;
        }

        String defaultSmsPkg;
        try {
            defaultSmsPkg = android.provider.Telephony.Sms.getDefaultSmsPackage(context);
        } catch (Throwable t) {
            defaultSmsPkg = null;
        }
        if (defaultSmsPkg == null || defaultSmsPkg.length() == 0) {
            defaultSmsPkg = "com.google.android.apps.messaging";
        }

        StringBuilder cmd = new StringBuilder("PATH=/system/bin:/system/xbin:$PATH CLASSPATH=");
        cmd.append(q(apkPath));
        cmd.append(" /system/bin/app_process /system/bin com.example.smsspoofing.RootSmsBroadcaster ");
        cmd.append(q(sender));
        cmd.append(" ");
        cmd.append(q(body));
        cmd.append(" ");
        cmd.append(q(defaultSmsPkg));

        int check = runSuCode("true");
        if (check != 0) {
            return -1;
        }
        return runSuCode(cmd.toString());
    }

    public static boolean insertSent(String address, String body, long date, long threadId) {
        try {
            StringBuilder sb = new StringBuilder(
                    "PATH=/system/bin:/system/xbin:$PATH content insert --uri content://sms/sent --bind address:s:");
            if (address == null) address = "";
            sb.append(q(address));
            sb.append(" --bind body:s:");
            if (body == null) body = "";
            sb.append(q(body));
            sb.append(" --bind date:l:");
            sb.append(date);
            sb.append(" --bind date_sent:l:");
            sb.append(date);
            sb.append(" --bind type:i:2 --bind read:i:1");
            if (threadId > 0) {
                sb.append(" --bind thread_id:l:");
                sb.append(threadId);
            }
            return runSu(sb.toString()) == 0;
        } catch (Throwable unused) {
            return false;
        }
    }

    public static int runSu(String str) {
        return runSuCode(str) == 0 ? 0 : -1;
    }

    public static int runSuCode(String str) {
        String[] arr;
        if (cachedSu != null) {
            arr = new String[]{cachedSu,
                    "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                    "/data/adb/magisk/su", "/data/adb/ksu/bin/su",
                    "/data/adb/apatch/bin/su", "/data/adb/su", "su"};
        } else {
            arr = new String[]{
                    "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                    "/data/adb/magisk/su", "/data/adb/ksu/bin/su",
                    "/data/adb/apatch/bin/su", "/data/adb/su", "su"};
        }
        int last = -1;
        for (String bin : arr) {
            int rc = runQuiet(bin, str);
            if (rc == 0) {
                cachedSu = bin;
                return 0;
            }
            if (rc >= 2 && rc <= 6) {
                cachedSu = bin;
                return rc;
            }
            if (rc > 0) {
                last = rc;
            }
        }
        if (last != -1) {
            return last;
        }
        int rc = runQuiet("/system/bin/sh", "su -c " + q(str));
        if (rc == 0) return 0;
        return rc > 0 ? rc : last;
    }

    public static String runSuOut(String str) {
        String[] arr;
        if (cachedSu != null) {
            arr = new String[]{cachedSu,
                    "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                    "/data/adb/magisk/su", "/data/adb/ksu/bin/su",
                    "/data/adb/apatch/bin/su", "su"};
        } else {
            arr = new String[]{
                    "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                    "/data/adb/magisk/su", "/data/adb/ksu/bin/su",
                    "/data/adb/apatch/bin/su", "su"};
        }
        for (String bin : arr) {
            Process processStart = null;
            try {
                ProcessBuilder pb = new ProcessBuilder(bin, "-c", str);
                pb.redirectErrorStream(true);
                processStart = pb.start();
                final Process p = processStart;
                final StringBuilder sb = new StringBuilder();
                Thread reader = new Thread(() -> readInto(p, sb));
                reader.start();
                Thread killer = new Thread(() -> killAfterTimeout(p));
                killer.setDaemon(true);
                killer.start();
                int rc = processStart.waitFor();
                killer.interrupt();
                reader.join(2000L);
                if (rc == 0) {
                    cachedSu = bin;
                }
                String out = sb.toString().trim();
                if (out.isEmpty()) {
                    out = "(rc=" + rc + ")";
                }
                if (out.length() > 3000) {
                    out = out.substring(0, 3000);
                }
                return out;
            } catch (Throwable unused) {
                // try next su binary
            } finally {
                if (processStart != null) {
                    try { processStart.destroy(); } catch (Throwable unused2) {}
                }
            }
        }
        return "❌ root nahi mila";
    }

    /** Renamed from lambda$runSuOut$0 to avoid javac lambda-synthesis name clash. */
    private static void readInto(Process process, StringBuilder sb) {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            int lines = 0;
            String line;
            while ((line = br.readLine()) != null && lines < 500) {
                sb.append(line).append('\n');
                lines++;
            }
        } catch (Throwable unused) {
        }
    }

    /** Renamed from lambda$runSuOut$1 to avoid javac lambda-synthesis name clash. */
    private static void killAfterTimeout(Process process) {
        try {
            Thread.sleep(TIMEOUT_MS);
            process.destroy();
        } catch (Throwable unused) {
        }
    }

    private static int runQuiet(String str, String str2) {
        Process processExec = null;
        try {
            processExec = Runtime.getRuntime().exec(new String[]{str, "-c", str2});
            final Process p = processExec;
            drain(processExec.getInputStream());
            drain(processExec.getErrorStream());
            Thread killer = new Thread(() -> {
                try {
                    Thread.sleep(TIMEOUT_MS);
                    p.destroy();
                } catch (Throwable unused) {
                }
            });
            killer.setDaemon(true);
            killer.start();
            int rc = processExec.waitFor();
            killer.interrupt();
            return rc;
        } catch (Throwable unused3) {
            return -1;
        } finally {
            if (processExec != null) {
                try { processExec.getInputStream().close(); } catch (Throwable unused4) {}
                try { processExec.getErrorStream().close(); } catch (Throwable unused5) {}
            }
        }
    }

    private static void drain(final InputStream inputStream) {
        if (inputStream == null) return;
        Thread t = new Thread(() -> {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(inputStream, "UTF-8"))) {
                while (br.readLine() != null) { /* discard */ }
            } catch (Throwable unused) {
            }
        });
        t.setDaemon(true);
        t.start();
    }
}