package com.example.smsspoofing;

import android.content.Intent;
import java.io.Serializable;
import java.lang.reflect.Method;

/* loaded from: classes.dex */
public final class RootSmsBroadcaster {
    private static final int BCAST_FLAGS = 285212672; // 0x11000000

    private RootSmsBroadcaster() {
    }

    private static Object[] buildArgs(Class<?>[] clsArr, Intent intent) {
        Object[] objArr = new Object[clsArr.length];
        int i = 0;
        int i2 = 0;
        for (int i3 = 0; i3 < clsArr.length; i3++) {
            Class<?> cls = clsArr[i3];
            if (cls == Intent.class) {
                objArr[i3] = intent;
            } else if (cls == Boolean.TYPE) {
                objArr[i3] = Boolean.FALSE;
            } else if (cls == Integer.TYPE) {
                i++;
                if (i == 1) {
                    objArr[i3] = 0;      // resultCode
                } else if (i == 2) {
                    objArr[i3] = -1;     // appOp = OP_NONE
                } else if (i == 3) {
                    objArr[i3] = -2;     // userId = USER_CURRENT
                } else {
                    objArr[i3] = 0;
                }
            } else if (cls == String.class) {
                objArr[i3] = null;
            } else if (cls == String[].class) {
                i2++;
                objArr[i3] = i2 == 1
                        ? new String[]{"android.permission.RECEIVE_SMS"}
                        : null;
            } else {
                objArr[i3] = null;
            }
        }
        return objArr;
    }

    private static Intent makeIntent(String str, byte[] bArr, String str2) {
        Intent intent = new Intent(str);
        intent.putExtra("pdus", (Serializable) new Object[]{bArr});
        intent.putExtra("format", "3gpp");
        intent.putExtra("subscription", 1);
        intent.putExtra("android.telephony.extra.SUBSCRIPTION_INDEX", 1);
        intent.addFlags(BCAST_FLAGS);
        if (str2 != null) {
            intent.setPackage(str2);
        }
        return intent;
    }

    private static Object getAm() {
        try {
            Method declaredMethod = Class.forName("android.app.ActivityManager")
                    .getDeclaredMethod("getService");
            declaredMethod.setAccessible(true);
            Object objInvoke = declaredMethod.invoke(null);
            if (objInvoke != null) {
                return objInvoke;
            }
        } catch (Throwable unused) {
        }
        try {
            Object objInvoke2 = Class.forName("android.os.ServiceManager")
                    .getDeclaredMethod("getService", String.class)
                    .invoke(null, "activity");
            if (objInvoke2 == null) {
                return null;
            }
            return Class.forName("android.app.IActivityManager$Stub")
                    .getMethod("asInterface", Class.forName("android.os.IBinder"))
                    .invoke(null, objInvoke2);
        } catch (Throwable unused2) {
            return null;
        }
    }

    private static Method findTarget() throws Exception {
        Method method = null;
        Method method2 = null;
        for (Method method3 : Class.forName("android.app.IActivityManager").getDeclaredMethods()) {
            String name = method3.getName();
            if ("broadcastIntentWithFeature".equals(name) && method == null) {
                method = method3;
            } else if ("broadcastIntent".equals(name) && method2 == null) {
                method2 = method3;
            }
        }
        return method != null ? method : method2;
    }

    private static Method findAlternate(Method method) throws Exception {
        String str = "broadcastIntentWithFeature".equals(method.getName())
                ? "broadcastIntent" : "broadcastIntentWithFeature";
        for (Method method2 : Class.forName("android.app.IActivityManager").getDeclaredMethods()) {
            if (str.equals(method2.getName())) {
                return method2;
            }
        }
        return null;
    }

    private static int invoke(Object obj, Method method, Intent intent) {
        try {
            method.setAccessible(true);
            method.invoke(obj, buildArgs(method.getParameterTypes(), intent));
            return 0;
        } catch (Throwable unused) {
            return -1;
        }
    }

    public static void main(String[] args) {
        if (args == null || args.length < 2) {
            System.exit(1); // bad args
        }
        String sender = args[0];
        String body = args[1];

        byte[] pdu = RootSmsPdu.createSmsPdu(sender, body);
        if (pdu == null || pdu.length == 0) {
            System.exit(2); // bad PDU
        }

        String targetPkg = "com.google.android.apps.messaging";
        if (args.length >= 3) {
            String a2 = args[2];
            if (a2 != null && a2.length() > 0) {
                targetPkg = a2;
            }
        }

        Intent smsReceived = makeIntent("android.provider.Telephony.SMS_RECEIVED", pdu, null);
        Intent smsDeliver  = makeIntent("android.provider.Telephony.SMS_DELIVER",  pdu, targetPkg);

        Object am = getAm();
        if (am == null) {
            System.exit(4); // no IActivityManager
        }
        Method target;
        try {
            target = findTarget();
        } catch (Throwable t) {
            System.exit(4);
            return;
        }
        if (target == null) {
            System.exit(3); // no broadcast method
        }
        Method alternate;
        try {
            alternate = findAlternate(target);
        } catch (Throwable t) {
            alternate = null;
        }

        int rc1 = invoke(am, target, smsReceived);
        if (rc1 != 0 && alternate != null) {
            rc1 = invoke(am, alternate, smsReceived);
        }
        int rc2 = invoke(am, target, smsDeliver);
        if (rc2 != 0 && alternate != null) {
            rc2 = invoke(am, alternate, smsDeliver);
        }

        if (rc1 == 0) {
            System.exit(0); // both broadcasts OK
        }
        if (rc2 == 0) {
            System.exit(6); // only SMS_DELIVER succeeded
        }
        System.exit(5);     // both failed
    }
}